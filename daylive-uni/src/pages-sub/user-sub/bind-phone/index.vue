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
					this.handleAuthFail(detail)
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
			/**
			 * 未拿到 code 时的兜底：区分用户取消、能力未开通、基础库过低、其它异常
			 * 微信仅在新版基础库返回 code，旧版只返回 encryptedData + iv，后端只认 code
			 */
			handleAuthFail(detail) {
				const errMsg = detail.errMsg || ''
				console.error('[getPhoneNumber]', detail)

				// 用户主动取消 / 拒绝：静默返回
				if (/deny|cancel/i.test(errMsg)) return

				if (detail.encryptedData) {
					return uni.showModal({
						title: '微信版本过低',
						content: '当前微信版本不支持手机号快速验证，请升级微信后重试。',
						showCancel: false
					})
				}

				// 常见于个人主体、未认证小程序，或未开通「手机号快速验证组件」
				if (/no permission|access denied|not support|invalid appid/i.test(errMsg)) {
					return uni.showModal({
						title: '无法获取手机号',
						content: '当前小程序未开通手机号快速验证能力（需非个人主体且已认证）。可稍后在设置中绑定。',
						showCancel: false
					})
				}

				uni.showModal({
					title: '获取手机号失败',
					content: errMsg || '微信未返回授权信息，请稍后重试。',
					showCancel: false
				})
			},
			back() {
				uni.navigateBack()
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
