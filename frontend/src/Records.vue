<script setup>
import {ref,computed} from 'vue'
import {go,useLab,period,fmt} from './store'
import Empty from './Empty.vue'
const props=defineProps(['page','title'])
const s=useLab(),query=ref(''),filter=ref(''),show=ref(false),row=ref(),action=ref(''),note=ref(''),condition=ref('')
const usage=props.page==='usage',repair=props.page==='reports',work=props.page==='maintenance'
const rows=computed(()=>{
 if(repair)return s.reports
 if(work)return s.data.maintenance
 if(usage)return s.bookings.filter(b=>b.check_in_at||(!s.admin&&b.state==='已通过'))
 return s.bookings
})
const state=r=>r.state||r.status||(r.finished_at?'已完工':'维修中')
const list=computed(()=>rows.value.filter(r=>(!filter.value||state(r)===filter.value)&&[r.device_name,r.full_name,r.user_no,r.description,r.maint_note].some(x=>x?.includes(query.value))))
const text=work?'同一次维修可以处理同一设备的多条报修。':repair?s.admin?'核实故障后，可安排维修或填写处理结果。':'报修提交后由管理员核实，学生不可撤回。核实前仍可申请预约。':usage?'预约通过后可在对应时段内签到，使用完毕请签退。':'湖北理工学院　 /　 计算机学院'
const names={in:'签到',out:'签退',approve:'通过',reject:'驳回',cancel:'取消预约',resolve:'处理报修',finish:'登记完工'}
function dialog(r,a){
 row.value=r;action.value=a;note.value='';condition.value='设备正常';show.value=true
}
async function send(){
 const r=row.value
 const url=work?'/admin/maintenance/'+r.maint_id+'/finish':repair?'/admin/reports/'+r.report_id:'/bookings/'+r.booking_id
 if(await s.write(url,{action:action.value,note:note.value,condition:condition.value,result:note.value}))show.value=false
}
</script>
<template>
<div class="row heading"><h1>{{title}}</h1>
 <button v-if="work||(!s.admin&&!usage)" @click="go('devices')">{{work?'新增维修保养':repair?'新增报修':'去预约'}}</button>
</div>
<p class="lead">{{text}}</p>
<article class="records">
 <h3>{{title}}　 {{rows.length}} 条</h3>
 <Empty v-if="!rows.length" :kind="page" :title="work?'暂无维修保养记录':repair?'暂无报修':usage?'暂无使用记录':'暂无预约'" :text="s.admin?'新记录将在此处显示。':repair?'查找出现故障的设备，填写问题和发生情况。':usage?'通过审批后可在此处签到。':'预约提交后，可在这里查看审批结果或取消申请。'" target="devices" :label="work||repair?'选择设备':s.admin?'':'浏览设备'"/>
 <template v-else>
  <div class="filters"><el-input clearable v-model.trim="query" placeholder="搜索设备或姓名"/><el-select v-model="filter" clearable placeholder="全部状态"><el-option v-for="key in new Set(rows.map(state))" :key="key" :value="key"/></el-select></div>
  <p v-if="!list.length">没有匹配的记录</p>
  <div v-for="r in list" :key="r.booking_id||r.report_id||r.maint_id" class="record">
   <div class="row"><h3>#{{r.booking_id||r.report_id||r.maint_id}}　{{r.device_name}}</h3>
    <span class="tag" :class="{orange:['待审批','待处理','维修中','处理中'].includes(state(r)),red:['已驳回','已取消','已过期'].includes(state(r))}">{{state(r)}}</span></div>
   <p v-if="s.admin&&r.full_name">{{r.full_name}}　{{r.user_no}}</p>
   <p>{{work?fmt(r.started_at)+' 至 '+fmt(r.finished_at):repair?fmt(r.report_time):period(r)+'　'+r.lab_name}}　{{r.maint_note||r.description||r.purpose}}</p>
   <p v-if="r.reviewer">审批人　{{r.reviewer}}　{{fmt(r.reviewed_at)}}　{{r.decision}}　{{r.review_note}}</p>
   <p v-if="r.cancel_reason">取消原因　{{r.cancel_reason}}</p>
   <p v-if="r.check_in_at">签到　{{fmt(r.check_in_at)}}　签退　{{fmt(r.check_out_at)}}　{{r.condition_note}}　{{r.usage_note}}</p>
   <p v-if="r.result">处理结果　{{r.result}}</p>
   <p v-if="r.reports">关联报修编号　{{r.reports}}</p>
   <div class="actions">
    <template v-if="s.admin">
     <template v-if="r.state==='待审批'"><button class="danger" @click="dialog(r,'reject')">驳回</button><button @click="dialog(r,'approve')">通过</button></template>
     <template v-if="repair&&r.status!=='已处理'">
      <button class="light" @click="go('maintenance',{id:r.device_id,reportId:r.report_id})">安排维修</button>
      <button @click="dialog(r,'resolve')">处理报修</button>
     </template>
     <button v-if="work&&!r.finished_at" @click="dialog(r,'finish')">登记完工</button>
    </template>
    <template v-else>
     <button v-if="!usage&&['待审批','已通过'].includes(r.state)" class="danger" @click="dialog(r,'cancel')">取消预约</button>
     <button v-if="r.state==='已通过'" @click="dialog(r,'in')">签到</button>
     <button v-if="r.state==='使用中'" @click="dialog(r,'out')">签退</button>
    </template>
   </div>
  </div>
 </template>
</article>
<el-dialog :title="names[action]+' · '+row?.device_name" v-model="show" width="min(470px,94vw)">
 <p v-if="action==='in'">确认现在签到并开始使用设备？</p>
 <label v-if="action==='out'">设备使用情况<el-input v-model="condition" maxlength="200"/></label>
 <label v-if="action!=='in'">{{action==='cancel'?'取消原因':action==='out'?'使用备注（选填）':action==='finish'?'处理结果（留空则保留报修待验收，填写后同步结单）':action==='resolve'?'处理结果':'审批意见（选填）'}}
  <el-input type="textarea" v-model="note" :rows="4" :maxlength="work||repair?300:200" show-word-limit/>
 </label>
 <div class="actions"><button class="light" @click="show=false">返回</button><button :disabled="s.busy" @click="send">确定{{names[action]}}</button></div>
</el-dialog>
</template>
