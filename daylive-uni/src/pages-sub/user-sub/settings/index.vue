<template>
	<!-- 提醒设置：接口只支持 enabled + remindTime 两个字段（GET/PUT /api/user/remind） -->
	<view class="dl-page">
		<view class="dl-pad">
			<text class="lead rise">让记录成为一种习惯，AI 小暖会在合适的时候提醒你</text>

			<view class="dl-card blk rise rise-1">
				<view class="blk__head">
					<view class="blk__text">
						<text class="blk__title">开启日记提醒</text>
						<text class="blk__sub">每天固定时间提醒我记录生活</text>
					</view>
					<switch :checked="enabled" color="#F7CE45" style="transform: scale(0.85)" @change="onRemind" />
				</view>
				<view class="dl-split"></view>
				<picker mode="time" :value="remindTime" :disabled="!enabled" @change="onTime">
					<view class="dl-item row">
						<text class="dl-item__label">提醒时间</text>
						<view class="dl-fill"></view>
						<text class="row__value" :class="{ 'row__value--off': !enabled }">{{ remindTime }}</text>
						<image class="row__chev" src="/static/icons/icon-chevron.png" mode="aspectFit" />
					</view>
				</picker>
			</view>

			<view class="tip rise rise-2">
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
	import * as userApi from '@/api/user'

	export default {
		data() {
			return {
				enabled: false,
				remindTime: '21:00',
				saving: false
			}
		},
		onShow() {
			this.load()
		},
		methods: {
			async load() {
				try {
					const data = await userApi.getRemind()
					if (data) {
						this.enabled = !!data.enabled
						this.remindTime = data.remindTime || this.remindTime
					}
				} catch (e) {
					/* 未登录或网络异常时保持默认值 */
				}
			},
			onRemind(e) {
				const next = e.detail.value
				this.enabled = next
				this.save(() => { this.enabled = !next })
			},
			onTime(e) {
				const next = e.detail.value
				const prev = this.remindTime
				this.remindTime = next
				this.save(() => { this.remindTime = prev })
			},
			/** 提交失败时执行 revert，把 UI 退回到服务端的状态 */
			async save(revert) {
				if (this.saving) return
				this.saving = true
				try {
					const payload = { enabled: this.enabled }
					if (this.enabled) payload.remindTime = this.remindTime
					await userApi.updateRemind(payload)
					uni.showToast({ title: this.enabled ? '已开启提醒' : '已关闭提醒', icon: 'none' })
				} catch (e) {
					if (revert) revert()
					uni.showToast({ title: (e && e.message) || '保存失败，请稍后重试', icon: 'none' })
				} finally {
					this.saving = false
				}
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
