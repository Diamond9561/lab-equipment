<script setup>
import {computed,onMounted,onUnmounted,ref,watch} from 'vue'
import {useRoute} from 'vue-router'
import {Grid,Monitor,UserFilled,Calendar,Tools,Menu,Refresh,ArrowDown} from '@element-plus/icons-vue'
import {useLab,go,avatar} from './store'
import Login from './Login.vue'
import Home from './Home.vue'
import Catalog from './Catalog.vue'
import Records from './Records.vue'
import Device from './Device.vue'
import Editor from './Editor.vue'
const s=useLab(),route=useRoute(),open=ref(false),editor=ref()
const expanded=ref('')
const menu=computed(()=>s.admin?[
 ['home','管理首页',Grid],
 ['assets','实验室与设备',Monitor,[['labs','实验室管理'],['categories','设备类别'],['devices','设备管理']]],
 ['schedule','预约与使用',Calendar,[['slots','预约时段'],['bookings','预约审批'],['usage','使用登记查询']]],
 ['repairs','报修与维护',Tools,[['reports','故障报修管理'],['maintenance','维修保养管理']]],
 ['users','用户管理',UserFilled]
]:[
 ['home','学生首页',Grid],
 ['assets','实验室与设备',Monitor,[['labs','实验室浏览'],['devices','设备大厅']]],
 ['activity','预约与报修',Calendar,[['bookings','我的预约'],['usage','使用登记'],['reports','故障报修']]],
 ['profile','个人中心',UserFilled]
])
const chosen=computed(()=>menu.value.flatMap(item=>item[3]||[item]).find(m=>m[0]===route.params.page)||menu.value[0])
const page=computed(()=>chosen.value[0])
const group=computed(()=>menu.value.find(item=>item[3]?.some(child=>child[0]===page.value))?.[0]||'')
watch([group,page,()=>s.me?.userId],()=>{expanded.value=group.value},{immediate:true})
function navigate(key){
 expanded.value=group.value
 open.value=false
 go(key)
}
const component=computed(()=>{
 if(page.value==='home'||page.value==='profile')return Home
 if(['devices','slots','maintenance'].includes(page.value)&&route.query.id)return Device
 if(['bookings','usage','reports','maintenance'].includes(page.value))return Records
 return Catalog
})
watch(()=>route.fullPath,()=>{open.value=false;window.scrollTo(0,0);s.load()})
const focus=()=>{if(!document.hidden)s.load()}
onMounted(()=>{s.load();document.addEventListener('visibilitychange',focus)})
onUnmounted(()=>document.removeEventListener('visibilitychange',focus))
</script>
<template>
<Login v-if="!s.data && !s.loading"/>
<div v-if="s.data" class="shell">
 <div class="veil" v-if="open" @click="open=false"></div>
 <aside :class="{open}">
  <div class="brand"><img src="/hbpu.png"><div>湖北理工学院<small>计算机学院实验室</small></div></div>
  <div class="caption">{{s.admin?'管理工作台　 /　 ADMIN':'学生服务　 /　 STUDENT'}}</div>
  <nav aria-label="主菜单">
   <div v-for="[key,name,icon,children] of menu" :key="key">
    <button :class="{active:page===key||group===key}" :aria-expanded="children?expanded===key:undefined"
      :aria-controls="children?'sub-'+key:undefined"
      @click="children ? expanded=expanded===key?'':key : navigate(key)">
     <component :is="icon"/>{{name}}<ArrowDown v-if="children" class="chevron"/>
    </button>
    <div v-if="children" v-show="expanded===key" :id="'sub-'+key" class="submenu">
     <button v-for="[child,label] of children" :key="child" :aria-current="page===child?'page':undefined" @click="navigate(child)">{{label}}</button>
    </div>
   </div>
  </nav>
  <footer>
   <div class="identity"><img v-if="avatar(s.me)" src="/avatar.png"><span v-else>{{s.me.fullName[0]}}</span><div>{{s.me.fullName}}<small>{{s.admin?'计算机学院':s.me.userNo}}</small></div></div>
   <button @click="s.logout()">退出登录</button>
  </footer>
 </aside>
 <main>
  <header>
   <Menu class="burger" @click="open=true"/>
   <div class="breadcrumb">
    <span>湖北理工学院计算机学院实验室</span>
    <span class="divider" aria-hidden="true">/</span>
    <strong aria-current="page">{{chosen[1]}}</strong>
   </div>
   <button @click="s.load()" :disabled="s.loading"><Refresh/>刷新数据</button>
  </header>
  <section>
   <component :is="component" :key="route.fullPath" :page="page" :title="chosen[1]" @edit="(...args)=>editor.show(...args)"/>
  </section>
 </main>
 <Editor ref="editor"/>
</div>
</template>
