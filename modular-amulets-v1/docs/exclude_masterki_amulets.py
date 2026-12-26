import json,pathlib,shutil,sys
root=pathlib.Path(sys.argv[1] if len(sys.argv)>1 else ".")/"config/masterki"
root.mkdir(parents=True,exist_ok=True)
p=root/"blocked_items.json"
data=json.loads(p.read_text(encoding="utf-8")) if p.exists() else {"blocked_items":[],"blocked_namespaces":[]}
if not isinstance(data,dict) or not isinstance(data.get("blocked_namespaces",[]),list):raise SystemExit("Invalid config; no changes made")
if "modularamulets" not in data.setdefault("blocked_namespaces",[]):data["blocked_namespaces"].append("modularamulets")
if p.exists():shutil.copy2(p,p.with_suffix(".json.before-amulets.bak"))
tmp=p.with_suffix(".tmp");tmp.write_text(json.dumps(data,ensure_ascii=False,indent=2)+"\n",encoding="utf-8");tmp.replace(p)
print("Modular Amulets excluded. Restart Masterki server; it removes forbidden products automatically.")
