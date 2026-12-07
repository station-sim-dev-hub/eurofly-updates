import math, random, wave, struct, os
SR = 48000
random.seed(20261207)

def wav(path, x, peak=0.89):
    m = max(1e-9, max(abs(v) for v in x))
    g = peak / m
    with wave.open(path, 'wb') as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes(b''.join(struct.pack('<h', int(max(-1, min(1, v*g))*32767)) for v in x))

def white(n):
    return [random.uniform(-1, 1) for _ in range(n)]

def pink(n):
    b0=b1=b2=b3=b4=b5=b6=0.0; out=[]
    for _ in range(n):
        w = random.uniform(-1,1)
        b0 = 0.99886*b0 + w*0.0555179; b1 = 0.99332*b1 + w*0.0750759
        b2 = 0.96900*b2 + w*0.1538520; b3 = 0.86650*b3 + w*0.3104856
        b4 = 0.55000*b4 + w*0.5329522; b5 = -0.7616*b5 - w*0.0168980
        out.append((b0+b1+b2+b3+b4+b5+b6+w*0.5362)*0.11); b6 = w*0.115926
    return out

def lowpass(x, fc):
    a = math.exp(-2*math.pi*fc/SR); y=0.0; out=[]
    for v in x:
        y = (1-a)*v + a*y; out.append(y)
    return out

def highpass(x, fc):
    lp = lowpass(x, fc)
    return [v-l for v,l in zip(x,lp)]

def biquad_bp(x, f0, q=0.8):
    w0 = 2*math.pi*f0/SR; alpha = math.sin(w0)/(2*q)
    b0 = alpha; b2 = -alpha; a0 = 1+alpha; a1 = -2*math.cos(w0); a2 = 1-alpha
    b0/=a0; b2/=a0; a1/=a0; a2/=a0
    x1=x2=y1=y2=0.0; out=[]
    for v in x:
        y = b0*v + b2*x2 - a1*y1 - a2*y2
        x2=x1; x1=v; y2=y1; y1=y; out.append(y)
    return out

def sine(freqs, n=None, phase0=0.0):
    if isinstance(freqs,(int,float)):
        freqs=[freqs]*n; n=len(freqs)
    ph=phase0; out=[]
    for f in freqs:
        out.append(math.sin(ph)); ph += 2*math.pi*f/SR
    return out

def env(n, a=0.01, d=0.2, s=0.0, hold=0.0):
    na=int(a*SR); nd=int(d*SR); nh=int(hold*SR)
    out=[]
    for i in range(n):
        if i < na: out.append(i/max(1,na))
        elif i < na+nh: out.append(1.0)
        elif i < na+nh+nd: out.append(max(0.0, 1-(i-na-nh)/max(1,nd)))
        else: out.append(s)
    return out

def mul(a,b): return [x*y for x,y in zip(a,b)]
def add(*ts):
    n=max(len(t) for t in ts); out=[0.0]*n
    for t in ts:
        for i,v in enumerate(t): out[i]+=v
    return out
def gain(t,g): return [v*g for v in t]
def pad(t,n): return t+[0.0]*(n-len(t))

def loopify(x, fade=0.4):
    nf=int(fade*SR)
    if len(x) <= 2*nf: return x
    body = x[:-nf]
    tail = x[-nf:]
    head = body[:nf]
    for i in range(nf):
        k=i/nf
        body[i] = head[i]*k + tail[i]*(1-k)
    return body

def sec(t): return int(t*SR)

# 1. terminal ambience (12 s loop)
n = sec(12)
base = gain(lowpass(pink(n), 700), 0.5)
murmur = [0.0]*n
t = 0.0
while t < 11.5:
    d = random.uniform(0.25, 0.9)
    ln = sec(d)
    burst = mul(biquad_bp(white(ln), random.uniform(280, 900), 1.1), env(ln, 0.08, d*0.9, 0.0))
    off = sec(t)
    for i in range(min(ln, n-off)): murmur[off+i] += burst[i]*random.uniform(0.25,0.6)
    t += random.uniform(0.12, 0.5)
amb = add(base, gain(murmur, 1.4), gain(lowpass(white(n), 90), 0.5))
wav('amb_terminal.wav', loopify(amb, 0.6))

# 2. turbofan loop (6 s)
n = sec(6)
rumble = gain(sine(88.0, n), 0.5)
rumble = mul(rumble, [1+0.06*math.sin(2*math.pi*7*i/SR) for i in range(n)])
whine = add(gain(sine(1550.0, n), 0.16), gain(sine(3100.0, n), 0.07))
air = gain(biquad_bp(white(n), 1200, 0.5), 1.5)
turb = add(rumble, whine, air, gain(lowpass(white(n), 400), 0.6))
wav('eng_turbofan.wav', loopify(turb, 0.5))

# 3. spool up (6 s)
n = sec(6)
freqs=[]; f=260.0
for i in range(n):
    k = i/n
    f = 260 + (2300-260)*(k**1.6)
    freqs.append(f)
whine = gain(sine(freqs, n), 0.28)
noise = white(n)
air = gain(biquad_bp(noise, 900, 0.5), 1.0)
lvl = [min(1.0, (i/n)**1.3) for i in range(n)]
air = [a*l for a,l in zip(air,lvl)]
rumble = gain(sine(70+60*lvl[0], n), 0.4)
rumble = [r*l for r,l in zip(rumble,lvl)]
body = add(whine, air, rumble)
body = mul(body, [min(1.0, i/sec(0.25)) for i in range(n)])
wav('eng_spoolup.wav', body)

# 4. turboprop loop (6 s)
n = sec(6)
pulses = [0.0]*n
period = SR/68.0
i=0.0
while i < n:
    ln = sec(0.05); e = env(ln, 0.002, 0.045, 0.0)
    for j in range(ln):
        idx = int(i)+j
        if idx < n: pulses[idx] += e[j]*random.uniform(0.7,1.0)
    i += period
prop = add(gain(pulses, 0.9), gain(biquad_bp(white(n), 700, 0.7), 0.8), gain(sine(120.0,n), 0.2))
wav('eng_turboprop.wav', loopify(prop, 0.5))

# 5. PA chime (4 notes)
notes = [830.6, 1046.5, 1244.5, 1046.5]
x = [0.0]
for k,f in enumerate(notes):
    ln = sec(0.9)
    bell = add(gain(sine(f, ln), 0.8), gain(sine(f*2.01, ln), 0.25), gain(sine(f*3.02, ln), 0.1))
    bell = mul(bell, env(ln, 0.004, 0.85, 0.0))
    seg = pad(bell, sec(0.36)+ln)
    off = sec(0.36*k)
    if len(x) < off+len(seg): x += [0.0]*(off+len(seg)-len(x))
    for i,v in enumerate(seg): x[off+i] += v
wav('chime_pa.wav', x)

# 6. ticket printer
n = sec(1.8)
mot = add(gain(sine(118.0,n),0.25), gain(sine(236.0,n),0.1))
clicks=[0.0]*n
i=0
while i < n:
    ln=sec(0.012); e=env(ln,0.001,0.01,0.0)
    for j in range(ln):
        if i+j<n: clicks[i+j]+= e[j]*random.uniform(0.5,1.0)
    i += int(SR*random.uniform(0.02,0.05))
x = mul(add(gain(mot,0.6), gain(clicks,1.2)), env(n, 0.01, 0.15, 0.0, hold=1.4))
wav('printer.wav', x)

# 7. stamp
n = sec(0.6)
thud = mul(gain(sine([110-(60*i/n) for i in range(n)], n), 0.9), env(n,0.002,0.5,0.0))
click = gain(highpass(white(n), 2000), 0.5)
click = mul(click, env(n,0.001,0.05,0.0))
wav('stamp.wav', add(thud, click))

# 8. scanner beep
n = sec(0.35)
x = mul(sine(1000.0, n), env(n, 0.005, 0.1, 0.0, hold=0.15))
wav('beep_scan.wav', add(x, gain(sine(2000.0,n),0.15)))

# 9. gate ok
n = sec(0.7)
a = mul(sine(700.0, n), env(n, 0.005, 0.2, 0.0, hold=0.15))
b = mul(sine(1050.0, n), env(n, 0.005, 0.2, 0.0, hold=0.15))
off=sec(0.2); x=[0.0]*n
for i in range(n):
    x[i] += a[i]
    if i>=off: x[i] += b[i-off]*0.9
wav('gate_ok.wav', x)

# 10. footstep
n = sec(0.4)
x = add(mul(gain(sine([95-(40*i/n) for i in range(n)], n), 0.8), env(n,0.002,0.3,0.0)),
        mul(gain(lowpass(white(n), 900), 0.7), env(n,0.001,0.08,0.0)))
wav('footstep.wav', x)

# 11. door latch (aircraft door)
n = sec(0.9)
click = mul(gain(highpass(white(n), 1500), 0.7), env(n,0.001,0.04,0.0))
thud = mul(gain(sine([80-(30*i/n) for i in range(n)], n), 0.9), env(n,0.003,0.6,0.0))
ring = mul(add(gain(sine(2100.0,n),0.12), gain(sine(3150.0,n),0.06)), env(n,0.004,0.5,0.0))
wav('door_latch.wav', add(click, thud, ring))

# 12. conveyor loop (4 s)
n = sec(4)
mot = add(gain(sine(62.0,n),0.3), gain(sine(124.0,n),0.15), gain(lowpass(white(n),300),0.4))
clat=[0.0]*n
i=0
while i < n:
    ln=sec(0.06); e=env(ln,0.001,0.05,0.0)
    for j in range(ln):
        if i+j<n: clat[i+j]+= e[j]*random.uniform(0.3,0.8)
    i += sec(0.5)
wav('conveyor.wav', loopify(add(mot, gain(clat,0.9)), 0.3))

# 13-16 UI
n = sec(0.07); wav('ui_click.wav', mul(gain(highpass(white(n), 1200), 1.0), env(n,0.001,0.06,0.0)))
n = sec(0.45)
a = mul(sine(880.0,n), env(n,0.004,0.18,0.0,hold=0.1)); b = mul(sine(1320.0,n), env(n,0.004,0.18,0.0,hold=0.1))
x=[0.0]*n
for i in range(n):
    x[i]+=a[i]
    if i>=sec(0.13): x[i]+=b[i-sec(0.13)]
wav('ui_ok.wav', x)
n = sec(0.4)
sq = [1.0 if math.sin(2*math.pi*150*i/SR)>=0 else -1.0 for i in range(n)]
wav('ui_error.wav', mul(add(gain(sq,0.5), gain(sine(75.0,n),0.4)), env(n,0.004,0.3,0.0)))
n = sec(0.55); x=[0.0]*n
for k in range(3):
    ln=sec(0.1); e=env(ln,0.003,0.07,0.0); off=sec(0.17*k)
    for j in range(ln):
        if off+j<n: x[off+j]+= e[j]*math.sin(2*math.pi*1200*j/SR)
wav('ui_alert.wav', x)
print("done")
