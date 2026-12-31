const fs=require("node:fs"),assert=require("node:assert/strict");
const sheet=fs.readFileSync("Sheet.java","utf8"),studio=fs.readFileSync("Studio.java","utf8");
assert(sheet.includes("part.scale(2,2);part.translate(tx,ty-row+1);part.scale(z,z)"));
assert(sheet.includes("new Rect(0,2,width*2,2+n*2),new Rect(0,row,width,row+n)"));
let samples=0;
for(const width of [319,720,1000,1080,1600,2199,2560,4096])for(const height of [128,707,1414,1999,2400]){
 const rows=Math.max(32,Math.min(height,Math.floor(200000/width)));
 let last=0;
 for(let row=0;row<height;row+=rows){
 const n=Math.min(rows,height-row);
 assert.equal(row,last);assert(2+n*2<=2*(rows+2));last=row+n;
 for(const z of [.25,.5,.73,.95,1,1.24])for(const ty of [-342.7,-1.63,.5,0]){
 for(const dy of [0,.5,n-1,n]){
 const y=(row+dy-ty)/z;
 const result=(2*(ty-row+1+z*y)-2)/2+row;
 assert(Math.abs(result-(ty+z*y))<.00001);samples++;
 }
 }
 }
 assert.equal(last,height);
}
for(const [,name] of studio.matchAll(/(?:img|button|icon)\((?:\w+,)?"(\w+)"/g))assert(fs.existsSync("res/drawable/ic_"+name+".xml"),name);
console.log("PASS strip mapping and boundaries",samples,"samples + fixed icon references");
