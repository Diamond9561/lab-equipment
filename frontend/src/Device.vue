<script setup>
import {computed,ref,watch} from 'vue'
import {useRoute} from 'vue-router'
import {Monitor,Box,Histogram} from '@element-plus/icons-vue'
import {ElMessage} from 'element-plus'
import {api,useLab,go,fmt,confirm,themes} from './store'
const props=defineProps(['page'])
defineEmits(['edit'])
const s=useLab(),q=useRoute().query,id=Number(q.id),date=ref(q.date||s.data.today),slots=ref([]),picked=ref(),note=ref('')
const device=computed(()=>s.data.devices.find(d=>d.device_id===id))
const mode=ref(props.page==='maintenance'?'maintenance':q.report&&!s.admin?'report':'detail')
const labels={book:'预约申请',report:'提交故障报修',maintenance:'新增维修保养'}
const reports=ref(q.reportId?[Number(q.reportId)]:[])
const candidates=computed(()=>s.reports.filter(r=>r.device_id===id&&r.status!=='已处理'))
const adding=ref(false),start=ref('08:00'),end=ref('09:00')
let seq=0
async function refresh(){
 const tick=++seq
 try{
  const rows=await api.get('/devices/'+id+'/slots',{params:{date:date.value}})
  if(tick!==seq)return
  slots.value=rows
  if(picked.value)picked.value=rows.find(r=>r.slot_id===picked.value.slot_id&&!disabled(r))
 }catch{slots.value=[];picked.value=null}
}
watch([date,()=>s.data],refresh,{immediate:true})
function disabled(t){
 return !!(t.expired||t.taken||(!s.admin&&(!t.open_flag||device.value.device_status!=='可预约')))
}
function times(t){return fmt(t.start_at).slice(11)+'–'+fmt(t.end_at).slice(11)}
async function choose(t){
 if(!s.admin){picked.value=t;return}
 if(props.page!=='slots')return go('slots',{id,date:date.value})
 if(await confirm('确定'+(t.open_flag?'关闭':'开放')+' '+times(t)+' 时段？'))await s.write('/admin/slots/'+t.slot_id+'?open='+!t.open_flag,{},'put')
}
function change(m){
 if(m==='book'&&!picked.value)return ElMessage.warning('请先选择可用时段')
 mode.value=m;note.value=''
}
function back(){
 const {id,back,report,reportId,date,...rest}=q
 go(back||'devices',rest)
}
async function add(){
 if(await s.write('/admin/slots',{deviceId:id,start:date.value+'T'+start.value+':00',end:date.value+'T'+end.value+':00'}))adding.value=false
}
async function submit(){
 if(!note.value.trim())return ElMessage.warning('请填写内容')
 if(mode.value==='book'){
  if(!picked.value)return change('detail')
  if(await s.write('/student/bookings',{slotId:picked.value.slot_id,purpose:note.value}))go('bookings')
  else change('detail')
 }else if(mode.value==='report'){
  if(await s.write('/student/reports',{deviceId:id,description:note.value}))go('reports')
 }else if(await s.write('/admin/maintenance',{deviceId:id,note:note.value,reports:reports.value}))go('maintenance')
}
</script>
<template>
<template v-if="device">
 <h1>{{labels[mode]||(s.admin?page==='slots'?'开放时段':'设备档案':'设备详情')}}　/　{{device.device_name}}</h1>
 <p class="lead">平台名称引自学校公开资料。设备配置、归属与可预约时段仅供课程演示。</p>
 <div class="split detail">
  <article>
   <div :class="['panel',themes[(id-1)%6]]"><component :is="[Monitor,Box,Monitor,Histogram,Box,Monitor][(id-1)%6]"/></div>
   <h2>{{device.device_name}}</h2>
   <p>{{device.category_name}} · {{device.model_spec||device.asset_no}}</p>
   <p>{{device.lab_name}}<small>{{device.location}}　{{device.asset_no}}</small></p>
   <span class="tag" :class="{orange:device.device_status!=='可预约'}">{{device.device_status}}</span>
   <div class="actions"><button class="light" @click="back">返回设备列表</button><button v-if="s.admin" @click="$emit('edit','devices',device)">编辑</button></div>
  </article>
  <article v-if="mode==='detail'">
   <h2>预约时段</h2>
   <div class="row date"><el-date-picker type="date" v-model="date" value-format="YYYY-MM-DD" :clearable="false"/><button v-if="s.admin&&page==='slots'" @click="adding=true">＋ 新增时段</button></div>
   <p>{{s.admin?page==='slots'?'点击未占用时段可切换开放状态。':'选择日期查看设备开放时间。':'请选择一个时段，灰色时段不可预约。'}}</p>
   <div class="times">
    <button v-for="t of slots" :key="t.slot_id" :class="{light:picked?.slot_id!==t.slot_id,orange:!t.open_flag}" :disabled="disabled(t)" @click="choose(t)">
     {{times(t)}}<small>{{t.expired?'已结束':t.taken?'已预约':!t.open_flag?'已关闭':''}}</small>
    </button>
   </div>
   <p v-if="!slots.length">当天没有开放时段，请选择其他日期。</p>
   <div class="actions" v-if="s.admin">
    <button class="light" :disabled="device.device_status==='维修中'" @click="go('maintenance',{id})">新增维修保养</button>
    <button v-if="page!=='slots'" @click="go('slots',{id,date})">查看开放时段</button><button v-else @click="go('slots')">返回时段列表</button>
   </div>
   <div class="actions" v-else>
    <button class="light" @click="change('report')">故障报修</button>
    <button :disabled="device.device_status!=='可预约'" @click="change('book')">预约申请</button>
   </div>
  </article>
  <article v-else>
   <h2>{{labels[mode]}}</h2>
   <p v-if="mode==='book'">{{date}}　{{picked?times(picked):'所选时段已不可用'}}</p>
   <label v-if="mode==='maintenance'">关联报修（可多选，保养可不选）
    <el-select multiple v-model="reports" placeholder="选择同一设备的未结报修">
     <el-option v-for="r in candidates" :key="r.report_id" :value="r.report_id" :label="'#'+r.report_id+' '+r.description"/>
    </el-select>
   </label>
   <label>{{mode==='book'?'实验用途':mode==='report'?'故障描述':'维修或保养内容'}}
    <el-input type="textarea" :rows="6" v-model="note" show-word-limit :maxlength="mode==='book'?200:300" :placeholder="mode==='book'?'请说明预约目的':mode==='report'?'请描述问题和发生情况':'请填写处理内容'"/>
   </label>
   <div class="actions"><button class="light" @click="mode==='maintenance'?go('devices',{id}):change('detail')">返回设备详情</button><button @click="submit" :disabled="s.busy">{{mode==='book'?'提交申请':mode==='report'?'提交报修':'开始维修保养'}}</button></div>
  </article>
 </div>
 <el-dialog title="新增时段" v-model="adding" width="min(440px,94vw)">
  <b>{{date}}　{{device.device_name}}</b>
  <label>开始时间<input type="time" v-model="start"></label><label>结束时间<input type="time" v-model="end"></label>
  <button @click="add" :disabled="!start||!end||s.busy">保存时段</button>
 </el-dialog>
</template>
<article v-else>未找到设备</article>
</template>
