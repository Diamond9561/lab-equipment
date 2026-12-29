<script setup>
import * as echarts from 'echarts/core'
import {BarChart} from 'echarts/charts'
import {TooltipComponent,GridComponent} from 'echarts/components'
import {CanvasRenderer} from 'echarts/renderers'
import {onMounted,onBeforeUnmount,watch,ref} from 'vue'
echarts.use([BarChart,TooltipComponent,GridComponent,CanvasRenderer])
const props=defineProps(['days']),root=ref()
let chart,observer
function update(){
 chart.setOption({grid:{top:30,bottom:30,left:36,right:20},tooltip:{trigger:'axis'},xAxis:{type:'category',data:props.days.map(d=>d[0])},yAxis:{type:'value',minInterval:1},series:[{name:'预约申请',type:'bar',barMaxWidth:28,itemStyle:{color:'#2358dd',borderRadius:[5,5,0,0]},data:props.days.map(d=>d[1])}]})
}
onMounted(()=>{chart=echarts.init(root.value);update();observer=new ResizeObserver(()=>chart.resize());observer.observe(root.value)})
watch(()=>props.days,update)
onBeforeUnmount(()=>{observer?.disconnect();chart?.dispose()})
</script>
<template><div ref="root" style="height:255px"></div></template>
