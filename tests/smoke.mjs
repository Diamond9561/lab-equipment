import assert from 'node:assert/strict'
const root='http://127.0.0.1:18081/api/'
async function request(token,path,body,status=200,method=body?'POST':'GET'){
 const r=await fetch(root+path,{method,headers:{Authorization:'Bearer '+token,'Content-Type':'application/json'},body:JSON.stringify(body)})
 const txt=await r.text()
 assert.equal(r.status,status,path+' '+txt.slice(0,200))
 return txt?JSON.parse(txt):null
}
const login=async userNo=>(await request('','login',{userNo,password:'Lab@123456'})).token
const admin=await login('TeacherZhang')
const id=Date.now()+''
const accounts=['a'+id,'b'+id]
const registration={userNo:accounts[0],fullName:'注册学生',password:'Lab@123456',userRole:'管理员',user_role:'管理员'}
await request('','register',{...registration,password:'short'},400)
await request('','register',{...registration,userNo:'   '},400)
await request('','register',{...registration,fullName:'  '},400)
await request('','register',registration,201)
await request('','register',registration,409)
await request(admin,'admin/users',{user_no:accounts[1],full_name:'测试学生',user_role:'学生',enabled_flag:1,password:'Lab@123456'})
const [a,b]=await Promise.all(accounts.map(login))
const dashboard=t=>request(t,'dashboard')
await request('','dashboard',undefined,401)
await request(a,'admin/devices',{},403)
const initial=await dashboard(a)
assert.equal(initial.me.userRole,'学生')
assert.equal(initial.me.fullName,'注册学生')
assert.ok(!initial.me.passwordHash)
assert.ok((await dashboard(admin)).users.some(u=>u.user_no===accounts[0]&&u.user_role==='学生'))
console.log('PASS 学生注册、字段校验、重复账号、角色限制、用户管理可见')
assert.ok(!initial.users && !initial.maintenance)
await request(admin,'admin/devices',{device_name:'测试设备',asset_no:id,device_status:'可预约',category_id:1,lab_id:1})
const deviceId=(await dashboard(admin)).devices.find(d=>d.asset_no===id).device_id
const when=initial.today
const slot={deviceId,start:when+'T00:00:00',end:when+'T23:59:59'}
await request(admin,'admin/slots',slot)
await request(admin,'admin/slots',slot,409)
const slots=()=>request(a,'devices/'+deviceId+'/slots?date='+when)
const slotId=(await slots())[0].slot_id
const book=(t,s=200)=>request(t,'student/bookings',{slotId,purpose:'并发测试'},s)
await request(admin,'admin/slots/'+slotId+'?open=false',{},200,'PUT')
await book(a,409)
await request(admin,'admin/slots/'+slotId+'?open=true',{},200,'PUT')
const results=await Promise.all([a,b].map(t=>fetch(root+'student/bookings',{method:'POST',headers:{Authorization:'Bearer '+t,'Content-Type':'application/json'},body:JSON.stringify({slotId,purpose:'并发测试'})})))
assert.deepEqual(results.map(r=>r.status).sort(),[200,409])
const [winner,other]=results[0].ok?[a,b]:[b,a]
const current=async t=>(await dashboard(t)).bookings.find(r=>r.slot_id===slotId)
assert.equal(await current(other),undefined)
let booking=(await current(winner)).booking_id
const change=(t,action,status)=>request(t,'bookings/'+booking,{action,note:'测试',condition:'设备正常'},status)
await change(other,'cancel',403)
await change(winner,'approve',403)
await change(winner,'cancel')
await book(a)
booking=(await current(a)).booking_id
await change(admin,'reject')
await book(b)
booking=(await current(b)).booking_id
await request(b,'student/reports',{deviceId,description:'核实测试'})
await change(admin,'approve',409)
await request(admin,'admin/reports/'+(await dashboard(b)).reports[0].report_id,{result:'正常'})
await change(admin,'approve')
await change(admin,'approve',409)
await change(b,'in')
await change(b,'in',409)
await change(b,'out')
assert.equal((await current(b)).booking_status,'已完成')
await request(b,'student/reports',{deviceId,description:'测试'})
const rid=(await dashboard(b)).reports[0].report_id
await request(admin,'admin/maintenance',{deviceId:1,note:'跨设备',reports:[rid]},409)
assert.equal((await dashboard(admin)).devices[0].device_status,'可预约')
await request(admin,'admin/maintenance',{deviceId,note:'检查',reports:[rid]})
const mid=(await dashboard(admin)).maintenance[0].maint_id
await request(admin,'admin/maintenance/'+mid+'/finish',{result:'恢复正常'})
assert.equal((await dashboard(b)).reports[0].status,'已处理')
console.log('PASS 角色与归属隔离、时段冲突、并发预约、取消与驳回重约、审批、签到签退、跨设备回滚、维修结单')
