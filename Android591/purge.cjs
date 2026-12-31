const {DatabaseSync}=require("node:sqlite"),assert=require("node:assert/strict"),fs=require("node:fs");
const main=fs.readFileSync("Main.java","utf8"),db=new DatabaseSync(":memory:");
for(const [,sql] of main.matchAll(/db\.execSQL\("(CREATE [^"]+)"\)/g))db.exec(sql);
db.exec("INSERT INTO books(title,pending,rev) VALUES('Kimia',0,'prior'); INSERT INTO pages(book,idx,ink) VALUES(1,0,X'AAFF'),(1,1,X'BBFF');");
db.exec("BEGIN");
for(const [,cols,prefix,suffix] of main.matchAll(/for\(String col:new String\[\]\{([^}]+)\}\)db.execSQL\("([^"]+)"\+col\+"([^"]+)"\)/g)){
 for(const column of JSON.parse("["+cols+"]"))db.exec(prefix+column+suffix);
}
for(const [,sql] of main.matchAll(/db.execSQL\("(UPDATE (?:books|pages) SET paper=1[^"]*)"\)/g))db.exec(sql);
db.exec("COMMIT");
assert.deepEqual([...db.prepare('SELECT hex(ink) data FROM pages ORDER BY ord,id').all()].map(r=>r.data),['AAFF','BBFF']);
assert.equal(db.prepare("SELECT count(*) n FROM pages WHERE paper=1").get().n,2);
assert.equal(db.prepare("SELECT pending FROM books WHERE id=1").get().pending,0);
console.log("PASS migration, ink, order and pending status");
db.exec("UPDATE books SET deleted=1, flags=3 WHERE id=1");
assert.equal(db.prepare("SELECT count(*) n FROM books WHERE deleted=0").get().n,0);
db.exec("UPDATE books SET deleted=0 WHERE id=1");
assert.equal(db.prepare("SELECT rev FROM books WHERE deleted=0 AND (flags & 1)!=0 AND (flags & 2)!=0").get().rev,"prior");
console.log("PASS trash, restore, pin and favourite flags");
for(const [,sql] of main.matchAll(/db.execSQL\("(INSERT INTO pages[^"]* SELECT [^"]*)"/g))db.prepare(sql);
console.log("PASS page statement preparation");const source=fs.readFileSync("Sync.java","utf8");
const update=db.prepare(source.match(/db\.execSQL\("(UPDATE books SET rev=\?,pending=CASE[^"]+)"/)[1]);
db.exec("UPDATE books SET updated=20,pending=1 WHERE id=1");
update.run("v2",10,1,"prior");
assert.equal(db.prepare("SELECT pending FROM books WHERE id=1").get().pending,1);
assert.equal(update.run("obsolete",20,1,"prior").changes,0);
update.run("v3",20,1,"v2");
assert.equal(db.prepare("SELECT pending FROM books WHERE id=1").get().pending,0);
console.log("PASS concurrent edit pending and stale revision guard");

const sync=fs.readFileSync('Sync.java','utf8'),studio=fs.readFileSync('Studio.java','utf8');
const clause=sync.match(/String clause="([^"]+)"/)[1];
const marker=sync.match(/"(UPDATE books SET title=\?,folder='',pending=1[^"]+)"/)[1];
const blank=sync.match(/"(INSERT INTO pages\(book,idx,ord,paper,format,bookmark\)[^"]+)"/)[1];
const filter=studio.match(/tab==5\?"(deleted>[^"]+)"/)[1];
db.exec("UPDATE books SET deleted=123; INSERT INTO books(title) VALUES('Tetap'); INSERT INTO recovery(book,title) VALUES(1,'Hilang'),(2,'Tetap'); INSERT INTO pages(book) VALUES(-1),(-2),(2)");
function purge(send){
 db.exec("BEGIN");
 db.prepare("DELETE FROM pages WHERE "+clause).run(1,1);
 db.exec("DELETE FROM recovery WHERE book=1");
 if(send){db.prepare(marker).run('VD-PURGE-52',999,9223372036854775807n,1);db.prepare(blank).run(1)}
 else db.exec("DELETE FROM books WHERE id=1");
 db.exec("COMMIT");
}
assert.equal(db.prepare("SELECT COUNT(*) n FROM books WHERE "+filter).get().n,1);
purge(true);
assert.equal(db.prepare("SELECT COUNT(*) n FROM books WHERE "+filter).get().n,0);
assert.equal(db.prepare("SELECT count(*) n FROM pages WHERE book=1 AND ink IS NULL AND source IS NULL").get().n,1);
assert.equal(db.prepare("SELECT COUNT(*) n FROM books WHERE pending=1 AND id=1 AND deleted=9223372036854775807").get().n,1);
purge(false);
assert.deepEqual(db.prepare("SELECT book FROM pages ORDER BY book").all().map(r=>r.book),[-2,2]);
assert.equal(db.prepare("SELECT title FROM recovery").get().title,"Tetap");
assert.equal(db.prepare("SELECT count(*) n FROM books").get().n,1);
console.log("PASS Android SQLite purge isolation, retry marker, recovery cleanup, filter");
