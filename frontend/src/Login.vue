<script setup>
import {reactive,ref} from 'vue'
import {api,useLab,router} from './store'
const s=useLab(), form=reactive({userNo:'',password:''}),busy=ref(false),error=ref('')
const registering=ref(false),fullName=ref(''),repeat=ref(''),success=ref('')
function switchMode(){
 registering.value=!registering.value
 form.password='';repeat.value='';fullName.value=''
 error.value='';success.value=''
}
async function submit(){
 if(busy.value)return
 busy.value=true;error.value='';success.value=''
 try{
  if(registering.value){
   if(!fullName.value)throw Error('请输入姓名')
   if(!/^[A-Za-z0-9]{1,24}$/.test(form.userNo))throw Error('学号只能包含数字和英文字母')
   if(form.password.length<8||!form.password.trim())throw Error('密码至少 8 位，不能全为空格')
   if(form.password!==repeat.value)throw Error('两次输入的密码不一致')
   await api.post('/register',{...form,fullName:fullName.value})
   switchMode()
   success.value='注册成功，请使用学号和密码登录'
   return
  }
  const r=await api.post('/login',form)
  sessionStorage.token=r.token
  await router.replace('/')
  await s.load()
 }catch(e){error.value=e.message}finally{busy.value=false}
}
</script>
<template>
<div class="login">
 <div class="brand"><img src="/hbpu.png"><div>湖北理工学院<small>计算机学院实验室</small></div></div>
 <div class="intro"><b>HBPU / SCHOOL OF COMPUTER SCIENCE</b>
  <h1>计算机学院实验室<br>设备预约管理系统</h1>
  <span>查找设备，安排实验，记录每一次探索。</span>
 </div>
 <svg class="machine" viewBox="0 0 300 230" fill="none" aria-hidden="true">
  <circle cx="150" cy="115" r="106" fill="#fff" fill-opacity=".08" stroke="#ffffff40"/>
  <circle cx="150" cy="115" r="81" fill="#fff" fill-opacity=".1"/>
  <path d="M50 52L102 104M6 148H60L96 114M196 90L235 48H268M210 146L239 178H283" stroke="#78e9ed" stroke-width="1.5"/>
  <g fill="#7fede9"><circle cx="48" cy="52" r="4"/><circle cx="6" cy="148" r="5"/><circle cx="268" cy="48" r="6"/><circle cx="283" cy="178" r="4"/></g>
  <path d="M79 100L150 135V181L79 145Z" fill="#2366b5"/><path d="M150 135L221 100V145L150 181Z" fill="#154c9b"/>
  <path d="M79 100L150 64L221 100L150 136Z" fill="#c2f1ff"/><path d="M94 100L150 72L206 100L150 128Z" fill="#68d9da"/>
  <path d="M135 99L145 104L168 92" stroke="#efffff" stroke-width="6"/>
  <path d="M83 122L150 156L217 122M89 113L116 127M89 134L116 148" stroke="#59ede0" stroke-width="4"/>
  <circle cx="202" cy="123" r="4" fill="white"/><circle cx="202" cy="141" r="4" fill="#6deedd"/>
 </svg>
 <form @submit.prevent="submit" :class="{registering}">
  <h2>{{registering?'学生注册':'欢迎登录'}}</h2>
  <p aria-live="polite" :class="{error,success}">{{error||success||(registering?'注册后使用学号登录':'请输入账号和密码')}}</p>
  <label>{{registering?'学号':'账号'}}<el-input v-model.trim="form.userNo" autocomplete="username" required maxlength="24" :placeholder="registering?'请输入学号':'请输入账号'"/></label>
  <label v-if="registering">姓名<el-input v-model.trim="fullName" autocomplete="name" required maxlength="40" placeholder="请输入姓名"/></label>
  <label>密码<el-input v-model="form.password" type="password" :autocomplete="registering?'new-password':'current-password'" show-password required :placeholder="registering?'请设置至少 8 位密码':'请输入密码'"/></label>
  <label v-if="registering">确认密码<el-input v-model="repeat" type="password" autocomplete="new-password" show-password required placeholder="请再次输入密码"/></label>
  <button type="submit" :disabled="busy">{{busy?'请稍候…':registering?'注册学生账号':'登 录'}}</button>
  <div class="switch">{{registering?'已有账号？':'还没有账号？'}}<button type="button" :disabled="busy" @click="switchMode">{{registering?'返回登录':'学生注册'}}</button></div>
 </form>
 <strong>明德　格物　经世　致用</strong>
</div>
</template>
<style scoped lang="scss">
.login{min-height:100dvh;display:flex;align-items:center;justify-content:space-between;position:relative;padding:8% 7%;color:white;background:radial-gradient(ellipse at 50% 105%,#0ab6bc,transparent 56%),linear-gradient(125deg,#0a2659,#2154c6 52%,#009eaa);overflow:hidden}
.brand{position:absolute;top:7%;font-size:clamp(18px,1.45vw,30px);img{width:4.5vw;min-width:50px}small{color:#c6edff}}
.intro{z-index:1;font-size:1.32vw;b{font-size:1.06vw;letter-spacing:.1em;color:#bdeeff}h1{font-size:4.25vw;line-height:1.28;margin:.32em 0 .25em;color:white;letter-spacing:0}}
.machine{position:absolute;left:34.8%;width:30.5%;bottom:1%}
form{z-index:1;background:#fafbfe;border-radius:1.6vw;width:29.3vw;min-width:330px;color:#153159;padding:2.85vw;box-shadow:0 22px 46px #08236330;font-size:clamp(15px,1.12vw,22px)}
h2{font-size:2.1em;margin:0}p{color:#57729a;margin:1em 0}.error{color:#c43450}
label{display:block;margin:1em 0}
:deep(.el-input){margin-top:.45em;font-size:inherit}:deep(.el-input__wrapper){height:3.2em;background:#f7f9fe;border-radius:.7em;padding:0 1em}
button[type=submit]{height:2.7em;font-size:1.2em;background:linear-gradient(100deg,#2455e1,#007cc3);width:100%}
.switch{margin-top:14px;text-align:center;color:#57729a;font-size:15px}
.switch button[type=button]{padding:4px;min-height:30px;background:transparent;color:#2053db;box-shadow:none}
.switch button:hover{text-decoration:underline}
.success{color:#007d69}
.registering{padding-block:clamp(22px,2vw,38px);label{margin:.7em 0}p{margin:.45em 0} :deep(.el-input__wrapper){height:2.75em}}
strong{position:absolute;bottom:7%;font-size:1.05vw;color:#c9f2ff}
@media(max-width:850px){.login{flex-direction:column;justify-content:center;gap:26px;padding:100px 18px 55px}.intro{font-size:14px;text-align:center;b{font-size:10px}h1{font-size:30px}}.brand{top:22px;left:22px}.machine{display:none}form{min-width:0;width:min(410px,100%);padding:26px;border-radius:20px}strong{font-size:12px;bottom:15px}}
</style>
