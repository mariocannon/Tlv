#!/usr/bin/env python3
"""
Play Jingle Bells on an OSDP card reader (e.g. ICT tSec/TSL in OSDP output mode).

The reader's buzzer is driven by the controller, not by a card or a config file, so this script
acts as a minimal OSDP controller (ACU) over a USB-RS485 adapter:
  - osdp_BUZ (0x6A) beeps each note (OSDP buzzers have a single "default tone": you get the rhythm)
  - osdp_LED (0x69) flashes the LED red/green/white in time with the notes

Wiring: reader RS485 A/B -> USB-RS485 adapter, reader 12V from a bench supply, panel DISCONNECTED
(only one controller may talk on the bus). Reader output mode must be OSDP; secure channel not used.

  pip install pyserial
  python3 jingle_osdp.py --port /dev/ttyUSB0            # Linux/macOS (COM3 on Windows)
  python3 jingle_osdp.py --dry-run                      # print the packets, no hardware
  python3 jingle_osdp.py --wav preview.wav --dry-run    # render what it will sound like
"""
import argparse
import struct
import sys
import time

# ------------------------------------------------------------------ the tune (public domain, 1857)
# (note, beats). Pitch only picks the LED colour; the buzzer has one tone.
VERSE = [("E", 1), ("E", 1), ("E", 2), ("E", 1), ("E", 1), ("E", 2),
         ("E", 1), ("G", 1), ("C", 1.5), ("D", 0.5), ("E", 4)]
MIDDLE_1 = [("F", 1), ("F", 1), ("F", 1.5), ("F", 0.5), ("F", 1), ("E", 1), ("E", 1), ("E", 0.5), ("E", 0.5),
            ("E", 1), ("D", 1), ("D", 1), ("E", 1), ("D", 2), ("G", 2)]
MIDDLE_2 = [("F", 1), ("F", 1), ("F", 1), ("F", 1), ("F", 1), ("E", 1), ("E", 1), ("E", 0.5), ("E", 0.5),
            ("G", 1), ("G", 1), ("F", 1), ("D", 1), ("C", 4)]
JINGLE_BELLS = VERSE + MIDDLE_1 + VERSE + MIDDLE_2

# OSDP LED colours: 0 black, 1 red, 2 green, 3 amber, 4 blue, 5 magenta, 6 cyan, 7 white
NOTE_COLOUR = {"C": 1, "D": 3, "E": 2, "F": 1, "G": 7}

# ------------------------------------------------------------------ OSDP framing
SOM = 0x53
CMD_POLL, CMD_LED, CMD_BUZ = 0x60, 0x69, 0x6A
REPLIES = {0x40: "ACK", 0x41: "NAK", 0x45: "PDID", 0x48: "LSTATR", 0x50: "RAW card", 0x53: "KEYPAD", 0x76: "CCRYPT"}


def crc16(data: bytes) -> int:
    """OSDP CRC: CRC-16/CCITT, poly 0x1021, seed 0x1D0F, no reflection (a.k.a. CRC-16/AUG-CCITT)."""
    crc = 0x1D0F
    for b in data:
        crc ^= b << 8
        for _ in range(8):
            crc = ((crc << 1) ^ 0x1021) if crc & 0x8000 else (crc << 1)
            crc &= 0xFFFF
    return crc


def packet(addr: int, seq: int, cmd: int, data: bytes = b"") -> bytes:
    """SOM ADDR LEN_LSB LEN_MSB CTRL CMD DATA CRC_LSB CRC_MSB (CTRL bit2 = CRC in use)."""
    length = 5 + 1 + len(data) + 2
    head = bytes([SOM, addr & 0x7F, length & 0xFF, length >> 8, 0x04 | (seq & 0x03), cmd]) + data
    return head + struct.pack("<H", crc16(head))


def buz(on_100ms: int, off_100ms: int = 0, count: int = 1, tone: int = 2) -> bytes:
    """osdp_BUZ: reader 0, tone code (2 = default tone, 1 = off), on/off time in 100 ms units, repeat count."""
    return bytes([0, tone, max(1, min(255, on_100ms)), max(0, min(255, off_100ms)), count])


def led(colour: int, hold_100ms: int) -> bytes:
    """osdp_LED record for LED 0: temporary solid colour for hold time, permanent state left unchanged."""
    timer = max(1, min(0xFFFF, hold_100ms))
    return bytes([0, 0,                 # reader, LED number
                  2, 1, 0, colour, colour,  # temp: set, on 100 ms, off 0, on colour, off colour (solid)
                  timer & 0xFF, timer >> 8,  # temp timer
                  0, 0, 0, 0, 0])           # permanent: no-op


def parse_reply(buf: bytes):
    """Return (reply_code, data) from a complete reply packet, or raise ValueError."""
    if len(buf) < 8 or buf[0] != SOM:
        raise ValueError("short or no SOM")
    length = buf[2] | (buf[3] << 8)
    pkt = buf[:length]
    if len(pkt) < length:
        raise ValueError("truncated")
    if crc16(pkt[:-2]) != struct.unpack("<H", pkt[-2:])[0]:
        raise ValueError("bad CRC")
    return pkt[5], pkt[6:-2]


# ------------------------------------------------------------------ bus
class Bus:
    def __init__(self, port, baud, addr, dry):
        self.addr, self.dry, self.seq = addr, dry, 0
        self.ser = None
        if not dry:
            import serial  # pyserial
            self.ser = serial.Serial(port, baud, timeout=0.2)

    def send(self, cmd, data=b"", label=""):
        pkt = packet(self.addr, self.seq, cmd, data)
        if self.dry:
            print(f"  -> {label:<22} {pkt.hex(' ')}")
            self._next()
            return 0x40, b""
        for attempt in range(3):
            self.ser.reset_input_buffer()
            self.ser.write(pkt)
            raw = self.ser.read(64)
            i = raw.find(bytes([SOM]))
            try:
                code, rdata = parse_reply(raw[i:] if i >= 0 else b"")
            except ValueError:
                continue  # resend with the same sequence number
            if code == 0x41:
                reason = rdata[0] if rdata else -1
                if reason == 0x04:  # sequence error: restart at 0
                    self.seq = 0
                    pkt = packet(self.addr, self.seq, cmd, data)
                    continue
                raise RuntimeError(f"reader NAK'd {label} (reason {reason})")
            self._next()
            return code, rdata
        raise RuntimeError("no valid reply - check wiring (A/B swapped?), baud, address, and that the reader is in OSDP mode")

    def _next(self):
        self.seq = 1 if self.seq == 3 else self.seq + 1


def play(bus, bpm, notes):
    beat = 60.0 / bpm
    for i, (note, beats) in enumerate(notes):
        dur = beats * beat
        on = max(1, round(dur * 10 * 0.75))   # leave a gap so repeated notes are distinct
        bus.send(CMD_LED, led(NOTE_COLOUR[note], round(dur * 10)), f"LED {note}")
        bus.send(CMD_BUZ, buz(on), f"BUZ {note} {beats}b")
        if not bus.dry:
            time.sleep(dur)
    bus.send(CMD_BUZ, buz(1, tone=1), "BUZ off")


def write_wav(path, bpm, notes, freq=2730.0, rate=22050):
    """Preview: the reader's single-tone beeps at the same timing (piezo buzzers sit around 2.4-4 kHz)."""
    import math, wave
    beat = 60.0 / bpm
    frames = bytearray()
    for _, beats in notes:
        dur = beats * beat
        on = max(0.1, round(dur * 10 * 0.75) / 10)
        for n in range(int(dur * rate)):
            t = n / rate
            amp = 0.0
            if t < on:
                amp = 0.35 * min(1.0, t * 200, (on - t) * 200)  # tiny fade to avoid clicks
            # square-ish piezo tone
            s = amp * (1 if math.sin(2 * math.pi * freq * t) >= 0 else -1) * 0.6 + amp * 0.4 * math.sin(2 * math.pi * freq * t)
            frames += struct.pack("<h", int(max(-1, min(1, s)) * 32767))
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(rate)
        w.writeframes(bytes(frames))


def main():
    ap = argparse.ArgumentParser(description="Play Jingle Bells on an OSDP reader's buzzer + LED")
    ap.add_argument("--port", help="serial port of the USB-RS485 adapter, e.g. /dev/ttyUSB0 or COM3")
    ap.add_argument("--baud", type=int, default=9600, help="OSDP baud rate (default 9600)")
    ap.add_argument("--addr", type=int, default=0, help="reader OSDP address (default 0)")
    ap.add_argument("--bpm", type=int, default=180, help="tempo in beats per minute (default 180)")
    ap.add_argument("--dry-run", action="store_true", help="print packets instead of sending")
    ap.add_argument("--wav", help="also write a WAV preview of the beeps")
    a = ap.parse_args()
    if a.wav:
        write_wav(a.wav, a.bpm, JINGLE_BELLS)
        print(f"Preview written to {a.wav}")
    if not a.dry_run and not a.port:
        ap.error("give --port, or use --dry-run")
    bus = Bus(a.port, a.baud, a.addr, a.dry_run)
    code, data = bus.send(CMD_POLL, label="POLL (sync)")
    print(f"Reader online ({REPLIES.get(code, hex(code))}). Jingle time!")
    play(bus, a.bpm, JINGLE_BELLS)
    print("Done. Merry Christmas!")


if __name__ == "__main__":
    try:
        main()
    except RuntimeError as e:
        sys.exit(f"Error: {e}")
