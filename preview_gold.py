from PIL import Image, ImageDraw, ImageFont
W,H = 1280, 720
img = Image.new("RGB",(W,H),"#141210")
d = ImageDraw.Draw(img)
try:
    fB = ImageFont.truetype("arialbd.ttf", 20); fM = ImageFont.truetype("arial.ttf", 14); fS = ImageFont.truetype("arial.ttf", 12)
except: fB=fM=fS=ImageFont.load_default()
# Light panel left, dark panel right
# Light (champagne)
d.rectangle([0,0,640,720], fill="#FBF6E9")
d.rectangle([0,0,640,64], fill="#C9A227")
d.text((24,18),"ISDM  —  Champagne Gold (light)", font=fB, fill="#1A1508")
# sidebar light
d.rectangle([0,64,180,720], fill="#F5EAD0")
for i,(t,c) in enumerate([("All Downloads","#1A1508"),("Documents","#2E9E62"),("Compressed","#7B5BD6"),("Music","#0EA5E9"),("Videos","#E5484D"),("Programs","#F59E0B")]):
    y=90+i*52
    if i==0: d.rectangle([8,y,172,y+44], fill="#F3D97B", outline="#C9A227", width=2); d.rectangle([8,y,12,y+44], fill="#C9A227")
    d.ellipse([20,y+13,40,y+33], fill=c)
    d.text((50,y+12),t, font=fM, fill="#1A1508" if i==0 else "#4A3F1E")
# list rows light
rows=[("ubuntu-24.04.iso",72,"#7B5BD6"),("trailer-4k.mp4",45,"#E5484D"),("podcast-ep12.mp3",100,"#0EA5E9")]
for i,(n,p,c) in enumerate(rows):
    y=96+i*120
    sel = (i==0)
    d.rounded_rectangle([200,y,620,y+100], radius=12, fill="#F3D97B" if sel else "#FFFEFA", outline="#C9A227" if sel else "#E3D3A3", width=2)
    if sel: d.rectangle([200,y+8,204,y+92], fill="#C9A227")
    d.rounded_rectangle([216,y+16,268,y+68], radius=14, fill="#EFE3F4" if i==0 else ("#FDE7E7" if i==1 else "#E2F2FD"))
    d.text((232,y+28),"↓", font=fB, fill=c)
    d.text((282,y+20),n, font=fM, fill="#1A1508")
    d.text((282,y+42),f"{p}%  •  4.2 MB/s", font=fS, fill="#4A3F1E" if sel else "#7A6A3A")
    d.rounded_rectangle([282,y+66,600,y+78], radius=6, fill="#EFE0B8")
    d.rounded_rectangle([282,y+66,282+int(318*p/100),y+78], radius=6, fill="#1A1508" if sel else "#C9A227")
# Dark (black gold)
d.rectangle([640,0,1280,64], fill="#0E0D0B", outline="#E8B923", width=2)
d.text((664,18),"ISDM  —  Black Gold (dark)", font=fB, fill="#FFD968")
d.rectangle([640,64,820,720], fill="#141210")
for i,(t,c) in enumerate([("All Downloads","#E8B923"),("Documents","#5BC08A"),("Compressed","#B79CFF"),("Music","#5AB8F0"),("Videos","#F2757A"),("Programs","#F5B454")]):
    y=90+i*52
    if i==0: d.rectangle([648,y,812,y+44], fill="#3A2E0A", outline="#E8B923", width=2); d.rectangle([648,y,652,y+44], fill="#E8B923")
    d.ellipse([660,y+13,680,y+33], fill=c)
    d.text((690,y+12),t, font=fM, fill="#FFD968" if i==0 else "#C9B98A")
for i,(n,p,c) in enumerate([("ubuntu-24.04.iso",72,"#B79CFF"),("trailer-4k.mp4",45,"#F2757A"),("podcast-ep12.mp3",100,"#5AB8F0")]):
    y=96+i*120
    sel=(i==0)
    d.rounded_rectangle([840,y,1260,y+100], radius=12, fill="#3A2E0A" if sel else "#1C1915", outline="#E8B923" if sel else "#000000", width=2)
    if sel: d.rectangle([840,y+8,844,y+92], fill="#E8B923")
    d.rounded_rectangle([856,y+16,908,y+68], radius=14, fill="#2A251C")
    d.text((872,y+28),"↓", font=fB, fill=c)
    d.text((922,y+20),n, font=fM, fill="#F5EAD0")
    d.text((922,y+42),f"{p}%  •  4.2 MB/s", font=fS, fill="#F5EAD0" if sel else "#A89868")
    d.rounded_rectangle([922,y+66,1240,y+78], radius=6, fill="#2A251C")
    d.rounded_rectangle([922,y+66,922+int(318*p/100),y+78], radius=6, fill="#E8B923")
img.save("gold-preview.png")
print("saved gold-preview.png")
