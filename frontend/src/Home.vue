<script setup>
import {computed,defineAsyncComponent} from 'vue'
import {Monitor,CircleCheck,Document,WarningFilled} from '@element-plus/icons-vue'
import {useLab,go,period,avatar,themes} from './store'
import Empty from './Empty.vue'
const Trend=defineAsyncComponent(()=>import('./Trend.vue'))
defineProps(['page','title'])
const s=useLab()
const stats=computed(()=>[
 ['设备总数',s.data.devices.length,Monitor,'devices'],
 ['待审批',s.bookings.filter(b=>b.state==='待审批').length,CircleCheck,'bookings'],
 ['使用中',s.bookings.filter(b=>b.state==='使用中').length,Document,'usage'],
 ['未结报修',s.reports.filter(r=>r.status!=='已处理').length,WarningFilled,'reports']
])
const todos=computed(()=>[['预约审批',stats.value[1][1]+' 条','bookings'],['故障报修',stats.value[3][1]+' 条','reports'],['暂停预约',s.data.devices.filter(d=>d.device_status!=='可预约').length+' 台','devices']])
const recent=computed(()=>[['近期预约',s.bookings,'bookings'],['我的报修',s.reports,'reports']])
const days=computed(()=>Array.from({length:7},(_,i)=>{
 const d=new Date(s.data.today);d.setUTCDate(d.getUTCDate()+i-6)
 const date=d.toISOString().slice(0,10)
 return [date.slice(5),s.bookings.filter(b=>b.created_at.startsWith(date)).length]
}))
</script>
<template>
<h1>{{title}}</h1>
<div v-if="page==='profile'" class="profile split">
 <article class="center"><img v-if="avatar(s.me)" src="/avatar.png"><div v-else class="initial">{{s.me.fullName[0]}}</div><h2>{{s.me.fullName}}</h2><p>{{s.me.userNo}}</p><span class="tag">学生</span></article>
 <article><h2>个人信息</h2>
  <div class="line" v-for="(v,k) in {姓名:s.me.fullName,学号:s.me.userNo,性别:s.me.gender||'未填写',学校:'湖北理工学院',院系:'计算机学院',用户角色:s.me.userRole}" :key="k"><b>{{k}}</b><span>{{v}}</span></div>
 </article>
</div>
<template v-else-if="!s.admin">
 <div class="hero">
  <h2>你好，{{s.me.fullName}}</h2><p>从设备大厅选择一台设备，开始你的{{s.bookings.length?'下一':'第一'}}次预约。</p>
  <button class="white" @click="go('devices')">浏览设备</button><button @click="go('bookings')">我的预约</button>
  <svg viewBox="0 0 200 130"><circle cx="105" cy="65" r="61" fill="#ffffff25" stroke="#ffffff65"/><circle cx="105" cy="65" r="45" fill="#ffffff22"/><path d="M80 52L105 37L130 52L105 67ZM80 60L103 73V94L80 81ZM108 73L131 60V81L108 94Z"/><circle cx="25" cy="89" r="4"/><circle cx="190" cy="39" r="4"/><circle cx="180" cy="103" r="4"/></svg>
 </div>
 <div class="split student">
  <article v-for="[name,rows,key] of recent" :key="key">
   <h3>{{name}}</h3>
   <Empty v-if="!rows.length" :kind="key" :title="key==='bookings'?'暂无预约':'暂无报修'" :text="key==='bookings'?'提交预约后，进度将在这里显示。':'设备异常时，可在这里提交故障描述。'" target="devices" :label="key==='bookings'?'去预约':'故障报修'"/>
   <div v-for="row in rows.slice(0,4)" :key="row.booking_id||row.report_id" class="line"><div><b>{{row.device_name}}</b><small>{{row.start_at?period(row):row.report_time}}</small></div><button class="light" @click="go(key)">{{row.state||row.status}}</button></div>
  </article>
 </div>
 <button class="foot" @click="go('labs')">实验室与实践平台　 →</button>
</template>
<template v-else>
 <p class="lead">设备概况与预约、报修记录。</p>
 <div class="stats">
  <button v-for="([name,value,icon,key],i) of stats" :key="key" :class="themes[i]" @click="go(key)"><span>{{name}}<strong>{{value}}</strong></span><component :is="icon"/></button>
 </div>
 <div class="split admin-home">
  <article><h3>近七日预约申请</h3><Trend v-if="days.some(d=>d[1])" :days="days"/><Empty v-else kind="chart" title="暂无预约数据" text="提交后统计将自动更新。" label="预约审批" target="bookings"/></article>
  <article><h3>待办事项</h3><div v-for="[name,value,key] of todos" :key="key" class="line"><b>{{name}}</b><span>{{value}}</span><button class="light" @click="go(key)">查看</button></div></article>
 </div>
 <button class="foot" @click="go('slots')">管理设备开放时段　 →</button>
</template>
</template>
