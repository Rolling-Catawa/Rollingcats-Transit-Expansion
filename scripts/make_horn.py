import sys
import wave

import numpy as np

RATE = 44100
DURATION = 1.4
ATTACK = 0.04
RELEASE = 0.15
NOTES = (311.13, 369.99)
HARMONICS = 8


def tone(frequency, t, rng):
    vibrato = 1 + 0.003 * np.sin(2 * np.pi * 5.0 * t + rng.uniform(0, np.pi))
    phase = 2 * np.pi * frequency * np.cumsum(vibrato) / RATE
    signal = np.zeros_like(t)
    for harmonic in range(1, HARMONICS + 1):
        weight = (1.0 / harmonic) * (1.0 if harmonic % 2 else 0.7)
        signal += weight * np.sin(harmonic * phase)
    return signal


def envelope(t):
    attack = np.clip(t / ATTACK, 0, 1)
    release = np.clip((DURATION - t) / RELEASE, 0, 1)
    return np.minimum(attack, release) ** 1.5


def main(out_path):
    rng = np.random.default_rng(20261211)
    t = np.arange(int(RATE * DURATION)) / RATE
    signal = sum(tone(note, t, rng) for note in NOTES)
    noise = rng.normal(0, 1, t.size)
    noise = np.convolve(noise, np.ones(32) / 32, mode='same')
    signal = signal + 0.05 * noise * signal.std()
    signal = np.tanh(1.6 * signal / np.abs(signal).max())
    signal = signal * envelope(t)
    signal = 0.9 * signal / np.abs(signal).max()
    pcm = (signal * 32767).astype('<i2')
    with wave.open(out_path, 'wb') as handle:
        handle.setnchannels(1)
        handle.setsampwidth(2)
        handle.setframerate(RATE)
        handle.writeframes(pcm.tobytes())


if __name__ == '__main__':
    main(sys.argv[1])
