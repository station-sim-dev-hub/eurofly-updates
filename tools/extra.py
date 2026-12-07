exec(open('make_sounds.py').read().split("# 1. terminal ambience")[0])
random.seed(4242)
# cabin ambience: very quiet air hiss + low rumble
n = sec(8)
x = add(gain(lowpass(white(n), 600), 0.25), gain(lowpass(pink(n), 200), 0.35), gain(sine(110.0, n), 0.05))
wav('amb_cabin.wav', loopify(x, 0.6), peak=0.30)
# luggage wheels rolling on terminal floor
n = sec(2.2)
pulses=[0.0]*n; i=0
while i < n:
    ln=sec(0.05); e=env(ln,0.001,0.045,0.0)
    for j in range(ln):
        if i+j<n: pulses[i+j]+= e[j]*random.uniform(0.4,0.9)
    i += int(SR*random.uniform(0.09,0.13))
roll = add(gain(biquad_bp(white(n), 900, 1.2), 0.5), gain(pulses, 0.8))
wav('luggage_wheels.wav', mul(roll, env(n,0.05,0.4,0.0,hold=1.2)))
# jet flyover with doppler-ish sweep
n = sec(7)
freqs=[]; f0=900.0
for i in range(n):
    k=i/n; f = f0*(1.0 - 0.55*math.sin(math.pi*k))
    freqs.append(max(80.0,f))
whine = gain(sine(freqs, n), 0.22)
air = gain(biquad_bp(white(n), 1100, 0.4), 1.0)
lvl = [math.sin(math.pi*(i/n))**1.2 for i in range(n)]
x = mul(add(whine, air, gain(lowpass(white(n), 250), 0.8)), lvl)
wav('flyover.wav', x)
# touchdown: tire chirp + thud
n = sec(1.4)
chirp = mul(add(gain(sine(2400.0,n),0.15), gain(biquad_bp(white(n), 3000, 3.0), 0.5)), env(n,0.005,0.35,0.0))
thud = mul(gain(sine([90-(50*i/n) for i in range(n)], n), 0.9), env(n,0.003,0.5,0.0))
wav('touchdown.wav', add(chirp, thud))
print('extra ok')
