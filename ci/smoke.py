import signal, json, os, pathlib, re, subprocess, sys, time, urllib.request, hashlib, threading
root=pathlib.Path("run")
mods=root/"mods"
mods.mkdir(parents=True,exist_ok=True)
(root/"eula.txt").write_text("eula=true\n")
(root/"server.properties").write_text("online-mode=false\nserver-ip=127.0.0.1\nserver-port=25576\nview-distance=2\nsimulation-distance=2\nlevel-type=minecraft:flat\n")
url="https://api.modrinth.com/v2/project/create/version?loaders=%5B%22neoforge%22%5D&game_versions=%5B%221.21.1%22%5D"
def get(url):
    return urllib.request.urlopen(urllib.request.Request(url,headers={"User-Agent":"DawnVision-CI/0.1.3 (GitHub Actions)"}),timeout=60)
with get(url) as r: versions=json.load(r)
files=[f for v in versions for f in v["files"] if f["filename"]=="create-1.21.1-6.0.10.jar"]
if not files: raise RuntimeError("Pinned Create 6.0.10 not found")
f=files[0]
with get(f["url"]) as r: data=r.read()
if hashlib.sha512(data).hexdigest()!=f["hashes"]["sha512"]: raise RuntimeError("Create hash mismatch")
(mods/f["filename"]).write_bytes(data)
print("Smoke test with pinned Create 6.0.10",flush=True)
proc=subprocess.Popen(["gradle","--no-daemon","runServer"],stdin=subprocess.PIPE,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True,bufsize=1,start_new_session=True)
ready=threading.Event()
fatal=threading.Event()
def read():
    for line in proc.stdout:
        print(line,end="",flush=True)
        if re.search(r'Done \([0-9.]+s\)! For help',line): ready.set()
        if 'Mod loading has failed' in line or 'Failed to register some entries' in line or 'Trying to access unbound value' in line: fatal.set()
thread=threading.Thread(target=read,daemon=True);thread.start()
try:
    deadline=time.monotonic()+240
    while not ready.is_set() and not fatal.is_set() and proc.poll() is None and time.monotonic()<deadline: time.sleep(.25)
    if not ready.is_set() or fatal.is_set(): raise RuntimeError("Server startup not confirmed")
    print("DAWN VISION SMOKE: server ready with Create",flush=True)
    proc.stdin.write("stop\n");proc.stdin.flush()
    try: proc.wait(timeout=10)
    except subprocess.TimeoutExpired:
        print("Startup verified; stopping isolated test process group",flush=True)
        os.killpg(proc.pid,signal.SIGTERM)
        try: proc.wait(timeout=10)
        except subprocess.TimeoutExpired: os.killpg(proc.pid,signal.SIGKILL);proc.wait()
finally:
    if proc.poll() is None: os.killpg(proc.pid,signal.SIGTERM)
