"""Render Bellwake's three original seabed impacts. Run python3 landing.py from source/."""
import numpy as np

import design as fx


def displacement(a, start, low, gain):
    """Boot contact, collapsing water cushion and impact transmitted through the suit."""
    fx.puff(a, start, .064, 915, 540, gain * .21, .001, 5)
    fx.puff(a, start, .182, 240, 141, gain * .35, .005, 4)
    fx.puff(a, start, .392, 93, 44, gain * .41, .013, 3.9)
    fx.ring(a, start, .53, low, gain * .85, 105, 5.1, .006)
    fx.ring(a, start + .007, .35, 1.94 * low, gain * .35, 77, 5.4, .003)
    fx.ring(a, start + .013, .29, 3.14 * low, gain * .18, 34, 5.7)
    fx.puff(a, start + .021, .54, 442, 318, gain * .145, .043, 3.2)


def wake(a, length, rng):
    # A rolling cloud of grit and bubbles trails the shorter metal transients.
    fx.puff(a, .058, length - .10, 156, 92, .175, .13, 2.9)
    fx.puff(a, .09, length - .115, 724, 333, .076, .098, 2.8)
    for _ in range(24):
        t = rng.uniform(.047, length - .16)
        level = rng.uniform(.05, .15) * np.exp(-3.6 * t)
        fx.puff(a, t, rng.uniform(.022, .073), rng.uniform(420, 1740), 406, level, .0014)
    for _ in range(11):
        t = rng.uniform(.103, length - .20)
        hz = rng.uniform(480, 1430)
        fx.ring(a, t, rng.uniform(.063, .14), hz, .053 * np.exp(-2.3*t), -.26*hz, 5, .003)


def echo(a, rng):
    # Filtered, diffuse reflections from the seabed and inside the pressure shell.
    n = len(a)
    time = fx.axis(.62)
    taps = rng.normal(size=len(time)) * np.exp(-time * 8)
    taps[time < .036] = 0
    taps /= np.linalg.norm(taps)
    hz = np.fft.rfftfreq(2*n, 1/fx.R)
    response = np.fft.rfft(taps, 2*n) / (1 + (hz/1120)**2)
    a += .27 * np.fft.irfft(np.fft.rfft(a, 2*n) * response, 2*n)[:n]


def landing(suit, duration):
    rng = np.random.default_rng(41247 + suit)
    a = fx.zeros(duration)
    # The boots land a fraction of a second apart. The frame takes the load next.
    low = (66, 48, 58)[suit]
    delay = (.034, .049, .039)[suit]
    displacement(a, .002, low, 1)
    displacement(a, delay, low * .92, .76)
    fx.metal(a, .008, (294, 122, 346)[suit], .235, .34)
    fx.metal(a, delay + .007, (238, 155, 207)[suit], .22, .41)
    if suit == 0:
        # Sounder: hollow brass shell, a short scrape, then the fin snaps back.
        fx.puff(a, .041, .44, 584, 197, .164, .049, 3.3)
        fx.ring(a, .051, .68, 121, .34, 29, 5, .012)
        fx.metal(a, .098, 448, .16, .31)
        fx.metal(a, .174, 623, .069, .18)
        fx.puff(a, .131, .57, 1198, 380, .083, .084, 3.4)
    elif suit == 1:
        # Breaker: heavy steel knee stops, followed by a slow hydraulic rebound.
        fx.ring(a, .083, .82, 46, .69, 35, 5.1, .009)
        fx.metal(a, .116, 178, .351, .46)
        fx.metal(a, .194, 236, .134, .28)
        fx.puff(a, .123, .65, 879, 427, .15, .043, 3.5)
        fx.press(a, .142, .29, 107, .09)
    else:
        # Lineman: load transferred to the back frame, then loose coupling clips.
        fx.ring(a, .058, .60, 98, .38, 52)
        fx.metal(a, .106, 214, .24, .34)
        for delay, hz, amp in ((.141, 593, .131), (.195, 779, .093), (.229, 551, .051)):
            fx.metal(a, delay, hz, amp, .19)
        fx.puff(a, .122, .44, 1470, 550, .104, .027, 3.7)
    wake(a, duration, rng)
    echo(a, rng)
    # Keep the metal audible above the bottom octave on small speakers.
    hz = np.fft.rfftfreq(len(a), 1 / fx.R)
    presence = (hz / 190)**2 / (1 + (hz / 190)**2)
    a = np.fft.irfft(np.fft.rfft(a) * (1 + (.32, .76, .53)[suit] * presence), len(a))
    return fx.finish(a, .155)


if __name__ == '__main__':
    for i, (name, duration) in enumerate(zip(fx.names, (1.07, 1.22, 1.12))):
        path = fx.dest / (name + '_land.ogg')
        fx.write(path, landing(i, duration))
        data = fx.read(path)
        assert len(data) == round(fx.R * duration) and np.max(np.abs(data)) < .95
        print(f'{path.name}  {duration:.2f}s  peak {np.max(np.abs(data)):.3f}  RMS {np.mean(data**2)**.5:.3f}')
