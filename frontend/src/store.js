import axios from 'axios'
import {defineStore} from 'pinia'
import {createRouter,createWebHashHistory} from 'vue-router'
import {ElMessage,ElMessageBox} from 'element-plus'
export const router=createRouter({history:createWebHashHistory(),routes:[{path:'/:page?',component:{render:()=>null}}]})
export const api=axios.create({baseURL:'/api',timeout:15000})
api.interceptors.request.use(c=>{
  if(sessionStorage.token)c.headers.Authorization='Bearer '+sessionStorage.token
  return c
})
api.interceptors.response.use(r=>r.data,e=>{
  if(e.response?.status===401 && sessionStorage.token)useLab().logout()
  const message=e.response?.data?.message||({401:'请重新登录',403:'没有操作权限',400:'请检查填写内容'})[e.response?.status]||'操作失败，请检查服务或刷新重试'
  ElMessage.error(message)
  return Promise.reject(Error(message))
})
export const useLab=defineStore('lab',{
 state:()=>({data:null,loading:false,busy:false}),
 getters:{
  me:s=>s.data?.me, admin:s=>s.data?.me.userRole==='管理员',
  bookings:s=>(s.data?.bookings||[]).map(b=>({...b,state:b.expired&&['待审批','已通过'].includes(b.booking_status)?'已过期':b.booking_status})),
  reports:s=>s.data?.reports||[]
 },
 actions:{
  logout(){sessionStorage.removeItem('token');this.data=null;router.replace('/')},
  async load(){
   if(!sessionStorage.token)return
   const token=sessionStorage.token
   this.loading=true
   try{const result=await api.get('/dashboard');if(sessionStorage.token===token)this.data=result}
   catch{}finally{this.loading=false}
  },
  async write(url,body,method='post'){
   if(this.busy)return false
   this.busy=true
   try{await api[method](url,body);ElMessage.success('操作成功');await this.load();return true}
   catch{await this.load();return false}finally{this.busy=false}
  }
 }
})
export function go(page,query={}){return router.push({path:'/'+page,query})}
export const fmt=v=>v?.replace('T',' ').slice(0,16)||'—'
export const period=b=>fmt(b.start_at)+' – '+fmt(b.end_at).slice(11)
export async function confirm(title){
 try{await ElMessageBox.confirm(title,'操作确认',{confirmButtonText:'确定',cancelButtonText:'取消'});return true}catch{return false}
}
export const themes=['blue','green','purple','orange','red','cyan']
export const avatar=me=>me.userNo==='202440405110'?'/avatar.png':''
