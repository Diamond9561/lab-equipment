<script setup>
import {computed,ref} from 'vue'
import {Monitor,Box,Histogram,Document,School} from '@element-plus/icons-vue'
import {useRoute} from 'vue-router'
import {useLab,go,themes} from './store'
const props=defineProps(['page','title'])
defineEmits(['edit'])
const s=useLab(),route=useRoute(),q=route.query,search=ref(''),role=ref('')
const lab=computed(()=>s.data.labs.find(l=>l.lab_id==q.lab))
const category=computed(()=>s.data.categories.find(c=>c.category_id==q.category))
const cards=computed(()=>s.data.devices.filter(d=>(!q.lab||d.lab_id==q.lab)&&(!q.category||d.category_id==q.category)))
const pages=computed(()=>Math.max(1,Math.ceil(cards.value.length/6)))
const n=computed(()=>Math.max(1,Math.min(Number(q.n)||1,pages.value)))
const hasCards=computed(()=>props.page==='devices'||lab.value||category.value)
const labels={users:'用户',labs:'实验室',devices:'设备',categories:'类别'}
const users=computed(()=>s.data.users?.filter(u=>(!role.value||u.user_role===role.value)&&(u.full_name+u.user_no).toLowerCase().includes(search.value.toLowerCase())))
function detail(id){
 go('devices',{...q,id,back:props.page})
}
</script>
<template>
<div class="row heading">
 <h1>{{lab?.lab_name||category?.category_name||title}}<span class="page-count" v-if="hasCards&&pages>1">{{n}} / {{pages}}</span></h1>
 <button v-if="s.admin&&labels[page]&&!lab&&!category" @click="$emit('edit',page)">＋ 新增{{labels[page]}}</button>
</div>
<template v-if="hasCards">
 <p class="lead">{{lab?lab.location+'　负责人 · '+lab.manager_name:'平台名称引自学校公开资料。设备配置、归属与可预约时段仅供课程演示。'}}</p>
 <div class="cards">
  <article v-for="d in cards.slice((n-1)*6,n*6)" :key="d.device_id">
   <div :class="['panel',themes[(d.device_id-1)%6]]">{{d.category_name}}<component :is="[Monitor,Box,Monitor,Histogram,Box,Monitor][(d.device_id-1)%6]"/></div>
   <h3>{{d.device_name}}</h3><p>{{d.lab_name}}</p>
   <div class="row"><span class="tag" :class="{orange:d.device_status!=='可预约'}">{{d.device_status}}</span><button @click="detail(d.device_id)">{{s.admin?'设备管理':'设备详情'}}</button></div>
  </article>
 </div>
 <article v-if="!cards.length">暂无设备</article>
 <div class="pager">
  <button class="white" v-if="lab||category" @click="go(page)">{{lab?'全部实验室':'全部类别'}}</button>
  <button class="white" v-if="n>1" @click="go(page,{...q,n:n-1})">上一页</button>
  <button class="white" v-if="n<pages" @click="go(page,{...q,n:n+1})">下一页</button>
 </div>
</template>
<template v-else-if="page==='labs'">
 <p class="lead">平台名称引自学校公开资料。设备配置、归属与可预约时段仅供课程演示。</p>
 <div class="labs">
  <article v-for="(l,i) in s.data.labs" :key="l.lab_id">
   <div :class="['panel',themes[i%6]]"><component :is="[Monitor,Box,Document,School][i%4]"/>{{['网络工程','科研平台','实验教学','实习实训'][l.lab_id-1]||l.lab_code}}</div>
   <h3>{{l.lab_name}}</h3>
   <div class="row"><p>{{s.admin?l.location+' · '+l.manager_name:'湖北理工学院 · 计算机学院'}}</p>
    <button v-if="s.admin" class="light" @click="$emit('edit',page,l)">编辑</button>
    <button class="light" @click="go(page,{lab:l.lab_id})">查看设备</button></div>
  </article>
 </div>
</template>
<template v-else-if="page==='users'">
 <p class="lead">学生 {{s.data.users.filter(u=>u.user_role==='学生').length}} 人　 /　 管理员 {{s.data.users.filter(u=>u.user_role==='管理员').length}} 人</p>
 <article class="table">
  <div class="filters"><el-input v-model.trim="search" clearable placeholder="搜索姓名、学号或账号"/><el-select v-model="role" clearable placeholder="全部角色"><el-option v-for="r in ['学生','管理员']" :key="r" :value="r"/></el-select><button class="light" @click="search='';role=''">重置</button></div>
  <el-table :data="users">
   <el-table-column prop="full_name" label="姓名" min-width="120"><template #default="{row}"><b class="mini">{{row.full_name[0]}}</b>{{row.full_name}}</template></el-table-column>
   <el-table-column prop="user_no" label="学号 / 账号" min-width="150"/>
   <el-table-column prop="gender" label="性别" width="70"/>
   <el-table-column label="角色" min-width="110"><template #default="{row}"><span class="tag" :class="{red:!row.enabled_flag}">{{row.enabled_flag?row.user_role:'已停用'}}</span></template></el-table-column>
   <el-table-column label="操作" min-width="265"><template #default="{row}">
    <button class="light" @click="$emit('edit','info',row)">详情</button>
    <button class="light" @click="$emit('edit','users',row)">编辑</button>
    <button class="light" @click="$emit('edit','password',row)">重置密码</button>
   </template></el-table-column>
  </el-table>
 </article>
</template>
<template v-else-if="page==='categories'">
 <p class="lead">按设备类别查看资产与归属。</p>
 <article>
  <div v-for="c in s.data.categories" :key="c.category_id" class="line">
   <div><b>{{c.category_name}}</b><small>{{c.description}}</small></div>
   <span>{{s.data.devices.filter(d=>d.category_id===c.category_id).length}} 台设备</span>
   <button class="light" @click="$emit('edit',page,c)">编辑</button>
   <button class="light" @click="go(page,{category:c.category_id})">查看设备</button>
  </div>
 </article>
</template>
<template v-else>
 <p class="lead">选择设备，设置开放时段。具体开放时间以学院通知为准。</p>
 <article class="columns"><div class="line" v-for="d in s.data.devices" :key="d.device_id"><b>{{d.device_name}}</b><span>{{d.device_status}}</span><button class="light" @click="go('slots',{id:d.device_id})">设置时段</button></div></article>
</template>
</template>
