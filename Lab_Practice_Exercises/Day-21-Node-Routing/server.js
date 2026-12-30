import http from 'node:http'
import fs from 'node:fs'
const file=new URL('./students.json',import.meta.url)
const rows=JSON.parse(fs.readFileSync(file,'utf8'))
http.createServer((req,res)=>{
 res.setHeader('Content-Type','application/json')
 if(req.url==='/api/students')return fs.createReadStream(file).pipe(res)
 const row=rows.find(s=>req.url==='/api/students/'+s.id)
 res.statusCode=row?200:404
 res.end(Buffer.from(JSON.stringify(row||{error:'Student not found'})))
}).listen(3100,'127.0.0.1')
