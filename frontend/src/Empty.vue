<script setup>
import {Calendar,Tools,Document,Histogram} from '@element-plus/icons-vue'
import {go} from './store'
defineProps(['kind','title','text','target','label'])
</script>
<template>
<div class="empty">
 <component :is="({bookings:Calendar,chart:Histogram,reports:Tools,maintenance:Tools})[kind]||Document"/>
 <h4>{{title}}</h4><p v-if="text">{{text}}</p>
 <button v-if="label" class="light" @click="go(target)">{{label}}</button>
</div>
</template>
