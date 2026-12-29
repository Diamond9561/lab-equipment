import {spawn,spawnSync} from 'node:child_process'
import {existsSync,readFileSync,writeFileSync,mkdirSync,rmSync} from 'node:fs'
import {randomBytes} from 'node:crypto'
import {fileURLToPath} from 'node:url'
import {setTimeout as delay} from 'node:timers/promises'
import {createServer} from 'node:net'

process.chdir(fileURLToPath(new URL('.',import.meta.url)))
const test=process.argv.includes('--test')
const dir=test?'.work/check':'.runtime'
const port=test?33319:33318
const web=test?18081:28687
const jar='backend/target/booking-1.1.0.jar'
const opts={windowsHide:true}
function run(cmd,args,options={}){
  const r=spawnSync(cmd,args,{...opts,stdio:'inherit',...options})
  if(r.error||r.status!==0) throw r.error||new Error(cmd+' 执行失败')
  return r.stdout
}
const mysqlArgs=['--no-defaults','--protocol=tcp','--host=127.0.0.1','--port='+port,'-uroot','--default-character-set=utf8mb4','--connect-timeout=3']
let mysql,java,dbEnv,closing=false
function stop(){
  if(closing)return
  closing=true
  if(java && java.exitCode===null) java.kill()
  if(mysql && mysql.exitCode===null) spawnSync('mysqladmin',[...mysqlArgs.filter(x=>!x.startsWith('--default-character')), 'shutdown'],{...opts,env:dbEnv,timeout:15000})
}
process.on('SIGINT',stop)
process.on('SIGTERM',stop)
async function free(port){
  await new Promise((resolve,reject)=>{
    const s=createServer()
    s.on('error',reject).listen(port,'127.0.0.1',()=>s.close(resolve))
  })
}
async function main(){
  await free(web)
  await free(port)
  if(!existsSync(jar))run('cmd.exe',['/d','/c','mvnw.cmd','-q','package'],{cwd:'backend'})
  if(!existsSync('frontend/dist/index.html')&&!process.argv.includes('--api')){
    if(!existsSync('frontend/node_modules'))run('cmd.exe',['/d','/c','npm.cmd','ci'],{cwd:'frontend'})
    run('cmd.exe',['/d','/c','npm.cmd','run','build'],{cwd:'frontend'})
  }
  mkdirSync(dir,{recursive:true})
  const base=run('powershell.exe',['-NoProfile','-Command','(New-Object -ComObject Scripting.FileSystemObject).GetFolder((Get-Location).Path).ShortPath'],{stdio:'pipe'}).toString().trim()
  const data=base+'/'+dir+'/data'
  const fresh=!existsSync(dir+'/data/mysql')
  const config=dir+'/mysql.json'
  if(fresh && !existsSync(config))writeFileSync(config,JSON.stringify({root:randomBytes(24).toString('hex'),app:randomBytes(24).toString('hex')}))
  const secret=JSON.parse(readFileSync(config))
  dbEnv={...process.env,MYSQL_PWD:secret.root}
  const sql=input=>run('mysql',mysqlArgs,{env:dbEnv,input,stdio:['pipe','inherit','inherit']})
  const dbArgs=['--no-defaults','--datadir='+data]
  if(fresh)run('mysqld',[...dbArgs,'--initialize-insecure','--console'])
  const init=dir+'/bootstrap.sql'
  if(!existsSync(dir+'/ready')){
    writeFileSync(init,"ALTER USER 'root'@'localhost' IDENTIFIED BY '"+secret.root+"';\n")
    dbArgs.push('--init-file='+base+'/'+init)
  }
  const launch=(cmd,args,env)=>spawn(cmd,args,{...opts,stdio:'inherit',env})
  mysql=launch('mysqld',[...dbArgs,'--port='+port,'--bind-address=127.0.0.1','--mysqlx=OFF','--console'],process.env)
  for(let i=0;i<45;i++){
    await delay(800)
    if(mysql.exitCode!==null)throw Error('MySQL 启动失败')
    const r=spawnSync('mysql',[...mysqlArgs,'-e','SELECT 1'],{...opts,env:dbEnv,stdio:'pipe'})
    if(r.status===0)break
    if(i===44)throw Error('无法访问本地 MySQL')
  }
  if(!existsSync(dir+'/ready')){
    rmSync(init,{force:true})
    sql(readFileSync('database/schema.sql'))
    sql(readFileSync('database/data.sql'))
    sql("CREATE USER 'lab_app'@'127.0.0.1' IDENTIFIED BY '"+secret.app+"'; GRANT SELECT,INSERT,UPDATE,DELETE ON lab_booking.* TO 'lab_app'@'127.0.0.1';")
    writeFileSync(dir+'/ready','ok')
  }
  java=launch('java',['-jar',jar,'--spring.web.resources.static-locations=file:./frontend/dist/'],{...process.env,DB_USER:'lab_app',DB_NAME:'lab_booking',DB_PASSWORD:secret.app,DB_PORT:String(port),SERVER_PORT:String(web)})
  for(let i=0;i<90;i++){
    await delay(1000)
    if(java.exitCode!==null)throw Error('后端启动失败')
    if(await fetch('http://127.0.0.1:'+web+'/api/dashboard').then(r=>r.status===401).catch(()=>false))break
    if(i===89)throw Error('后端未就绪')
  }
  console.log('实验室设备预约管理系统  http://127.0.0.1:'+web+'  Ctrl+C 停止')
  if(test){
    try{await import('./tests/smoke.mjs')
      if(!process.argv.includes('--api'))await import('./tests/browser.mjs')
    }finally{stop()}
  }else java.on('exit',stop)
}
main().catch(e=>{console.error(e);process.exitCode=1;stop()})


