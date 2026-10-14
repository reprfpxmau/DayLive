<template>
	<!-- 订阅提醒：配置日记提醒开关、提醒时间、提醒类型与微信消息通知 -->
	<view class="dl-page">
		<view class="dl-pad">
			<text class="lead rise">让记录成为一种习惯，AI 小暖会在合适的时候提醒你</text>

			<!-- 卡片①：开启日记提醒 -->
			<view class="dl-card blk rise rise-1">
				<view class="blk__head">
					<view class="blk__text">
						<text class="blk__title">开启日记提醒</text>
						<text class="blk__sub">每天早上提醒我记录生活</text>
					</view>
					<switch :checked="remindOn" color="#F7CE45" style="transform: scale(0.85)" @change="onRemind" />
				</view>
				<view class="dl-split"></view>
				<picker mode="time" :value="remindTime" @change="onTime">
					<view class="dl-item row">
						<text class="dl-item__label">提醒时间</text>
						<view class="dl-fill"></view>
						<text class="row__value">{{ remindTime }}</text>
						<image class="row__chev" src="/static/icons/icon-chevron.png" mode="aspectFit" />
					</view>
				</picker>
			</view>

			<!-- 卡片②：提醒类型 -->
			<SectionHeader title="提醒类型" />
			<view class="dl-card blk rise rise-2">
				<view v-for="(t, i) in remindTypes" :key="t.id" class="blk__row"
					:class="{ 'blk__row--line': i < remindTypes.length - 1 }">
					<view class="blk__text">
						<text class="blk__name">{{ t.name }}</text>
						<text class="blk__desc">{{ t.desc }}</text>
					</view>
					<switch :checked="t.on" color="#F7CE45" style="transform: scale(0.85)" @change="onType(t, $event)" />
				</view>
			</view>

			<!-- 卡片③：消息通知 -->
			<SectionHeader title="消息通知" />
			<view class="dl-card blk rise rise-3">
				<view class="blk__head">
					<text class="blk__title">微信消息通知</text>
					<switch :checked="wxOn" color="#F7CE45" style="transform: scale(0.85)" @change="onWx" />
				</view>
				<view class="dl-split"></view>
				<text class="blk__note">需要在小程序内授权「订阅消息」，每次授权可推送一次提醒</text>
			</view>

			<!-- 底部提示卡 -->
			<view class="tip rise rise-4">
				<view class="tip__mark">
					<image class="tip__icon" src="/static/icons/icon-bell.png" mode="aspectFit" />
				</view>
				<text class="tip__t">开启后可第一时间收到记录提醒，我们不会推送任何营销内容</text>
			</view>

			<view class="ver">
				<text class="ver__t">DayLive v1.0.0</text>
			</view>
		</view>
	</view>
</template>

<script>
	import SectionHeader from '@/components/common/SectionHeader.vue'
	import { REMIND_TYPES } from '@/config/constants.js'

	export default {
		components: { SectionHeader },
		data() {
			return {
				remindOn: true,
				remindTime: '21:00',
				wxOn: false,
				remindTypes: REMIND_TYPES.map(t => ({ ...t, on: t.id === 'mood' }))
			}
		},
		methods: {
			onRemind(e) {
				this.remindOn = e.detail.value
			},
			onTime(e) {
				this.remindTime = e.detail.value
			},
			onType(t, e) {
				t.on = e.detail.value
			},
			onWx(e) {
				this.wxOn = e.detail.value
				if (this.wxOn) {
					uni.showToast({ title: '已开启微信消息通知', icon: 'none' })
				}
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
