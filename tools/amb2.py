import math, random, wave, struct
exec(open('make_sounds.py').read().split("# 1. terminal ambience")[0])
random.seed(99)
n = sec(12)
# very calm terminal room tone: soft filtered noise, gentle distant murmur, no peaks
base = gain(lowpass(pink(n), 420), 0.55)
murmur = [0.0]*n
t = 0.0
while t < 11.0:
    d = random.uniform(0.6, 1.6)
    ln = sec(d)
    burst = mul(biquad_bp(white(ln), random.uniform(220, 520), 1.6), env(ln, 0.25, d*0.6, 0.0, hold=d*0.1))
    off = sec(t)
    for i in range(min(ln, n-off)): murmur[off+i] += burst[i]*random.uniform(0.12,0.28)
    t += random.uniform(0.9, 2.0)
amb = add(base, gain(murmur, 0.6), gain(lowpass(white(n), 80), 0.35))
amb = loopify(amb, 0.8)
wav('amb_terminal.wav', amb, peak=0.42)
print('ok')
