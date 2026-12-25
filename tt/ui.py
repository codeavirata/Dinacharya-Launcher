import re,sys,html
# finds a word on the screen (its text, or what a screen reader says for an icon) and prints where to tap
want=sys.argv[1]; how=sys.argv[2] if len(sys.argv)>2 else ''
x=open('u.xml',encoding='utf-8',errors='replace').read(); c=[]
for m in re.finditer(r'<node [^>]*>',x):
    n=m.group(0); g=lambda k:html.unescape((re.search(k+'="([^"]*)"',n) or [0,''])[1])
    b=list(map(int,re.findall(r'\d+',g('bounds')))) if g('bounds') else []
    if len(b)!=4 or b[2]<=b[0] or b[3]<=b[1]: continue
    for r,s in ((0,g('text')),(1,g('content-desc'))):
        if s==want: k=0
        elif s.startswith(want): k=2
        elif want in s: k=4
        else: continue
        c.append((k+r,b))
if not c: sys.exit(1)
c.sort(key=lambda q:q[0]); b=c[-1 if how=='last' else 0][1]
print((b[0]+b[2])//2,(b[1]+b[3])//2)
