<script setup>
import {computed,ref} from 'vue'
import {go,useLab,confirm} from './store'
const s=useLab(),visible=ref(false),kind=ref(''),form=ref({}),id=ref()
const titles={labs:'实验室',users:'用户',info:'用户详情',password:'重置密码',categories:'设备类别',devices:'设备'}
const keys={labs:'lab_id',users:'user_id',categories:'category_id',devices:'device_id'}
const fields=computed(()=>{
 const lists=(rows,k,v)=>rows.map(r=>[r[k],r[v]])
 return ({
 labs:[['lab_code','实验室编码',24],['lab_name','实验室名称',60],['location','楼栋及房间',100],['manager_id','负责人',lists(s.data.users?.filter(u=>u.user_role==='管理员'&&u.enabled_flag)||[],'user_id','full_name')]],
 categories:[['category_name','类别名称',50],['description','类别说明（选填）',200]],
 users:[['full_name','姓名',40],['user_no','学号 / 账号',24],['gender','性别',[['男','男'],['女','女']]],['user_role','角色',[['学生','学生'],['管理员','管理员']]],['enabled_flag','状态',[[1,'启用'],[0,'停用']]],...id.value?[]:[['password','初始密码（至少 8 位）',72]]],
 devices:[['device_name','设备名称',80],['asset_no','资产编号',40],['model_spec','规格型号（选填）',80],['lab_id','实验室',lists(s.data.labs,'lab_id','lab_name')],['category_id','设备类别',lists(s.data.categories,'category_id','category_name')],['device_status','状态',form.value.device_status==='维修中'?[['维修中','维修中']]:[['可预约','可预约'],['暂停预约','暂停预约']]]],
 password:[['password','新密码（至少 8 位）',72]]
 })[kind.value]
})
function show(type,row={}){
 kind.value=type;id.value=row[keys[type]]
 form.value={user_role:'学生',enabled_flag:1,manager_id:s.me.userId,device_status:'可预约',...row}
 visible.value=true
}
async function save(){
 const reset=kind.value==='password'
 const url=reset?'/admin/users/'+form.value.user_id+'/password':'/admin/'+kind.value
 if(await s.write(url,form.value,reset?'put':'post')){
  visible.value=false
  if(reset&&s.me?.userId===form.value.user_id)s.logout()
 }
}
async function remove(){
 if(await confirm('确定删除？存在关联记录的项目不能删除。')&&await s.write('/admin/'+kind.value+'/'+id.value,undefined,'delete')){
  visible.value=false;go(kind.value)
 }
}
defineExpose({show})
</script>
<template>
<el-dialog v-model="visible" :title="(keys[kind]?(id?'编辑':'新增'):'')+titles[kind]" width="min(460px,94vw)" destroy-on-close>
 <template v-if="kind==='info'">
  <div class="line" v-for="(v,k) in {姓名:form.full_name,账号:form.user_no,性别:form.gender,角色:form.user_role,状态:form.enabled_flag?'启用':'停用'}" :key="k"><b>{{k}}</b><span>{{v||'—'}}</span></div>
 </template>
 <form v-else @submit.prevent="save">
  <label v-for="[key,name,options] in fields" :key="key">{{name}}
   <el-select v-if="Array.isArray(options)" v-model="form[key]" :placeholder="'请选择'+name"><el-option v-for="[val,text] of options" :value="val" :label="text" :key="val"/></el-select>
   <el-input v-else v-model="form[key]" :type="key==='password'?'password':'text'" :maxlength="options" :required="!name.includes('选填')"/>
  </label>
  <div class="actions">
   <button v-if="id && kind!=='users'" class="danger" type="button" @click="remove">删除</button>
   <button class="light" type="button" @click="visible=false">取消</button>
   <button :disabled="s.busy">保存</button>
  </div>
 </form>
</el-dialog>
</template>
