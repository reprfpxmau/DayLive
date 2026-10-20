<template>
	<!-- 绑定手机号：微信官方手机号授权，绑定 / 更换共用 POST /api/user/phone -->
	<view class="dl-page bp">
		<view class="dl-pad">
			<view class="hero rise">
				<image class="hero__img" src="/static/images/mascot.png" mode="aspectFit" />
			</view>

			<text class="bp__title rise rise-1">微信手机号授权</text>
			<text class="bp__desc rise rise-2">为了保障您的账号安全{{ hasPhone ? '，请更换绑定手机号' : '，请绑定微信手机号' }}</text>

			<view class="points dl-card rise rise-3">
				<view v-for="(p, i) in points" :key="p" class="point"
					:class="{ 'point--line': i < points.length - 1 }">
					<image class="point__icon" src="/static/icons/icon-lock.png" mode="aspectFit" />
					<text class="point__t">{{ p }}</text>
				</view>
			</view>

			<button class="dl-btn dl-btn--block dl-btn--primary btn rise rise-4"
				open-type="getPhoneNumber" @getphonenumber="onGetPhone">
				<text>{{ hasPhone ? '更换绑定' : '立即绑定' }}</text>
			</button>

			<text class="bp__skip" @tap="back">暂不绑定</text>
		</view>
	</view>
</template>

<script>
	import { useUserStore } from '@/store/modules/user'
	import * as userApi from '@/api/user'

	export default {
		data() {
			return {
				points: ['仅用于账号安全验证', '不会获取您的通讯录等信息', '微信官方授权，安全可靠'],
				hasPhone: false
			}
		},
		onLoad() {
			this.hasPhone = !!((useUserStore().info || {}).phoneMasked)
		},
		methods: {
			async onGetPhone(e) {
				const detail = (e && e.detail) || {}
				if (!detail.code) {
					const msg = detail.errMsg || ''
					if (msg.indexOf('deny') === -1 && msg.indexOf('cancel') === -1) {
						uni.showToast({ title: '获取手机号失败，请重试', icon: 'none' })
					}
					return
				}
				uni.showLoading({ title: '绑定中', mask: true })
				try {
					const res = await userApi.bindPhone(detail.code)
					const store = useUserStore()
					if (res && res.phoneMasked) {
						store.info = Object.assign({}, store.info, { phoneMasked: res.phoneMasked })
					}
					await store.fetchInfo().catch(() => {})
					uni.hideLoading()
					uni.showToast({ title: '绑定成功', icon: 'success' })
					setTimeout(() => uni.navigateBack(), 700)
				} catch (err) {
					uni.hideLoading()
					uni.showToast({ title: (err && err.message) || '绑定失败，请稍后重试', icon: 'none' })
				}
			},
			back() {
				uni.navigateBack()
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
