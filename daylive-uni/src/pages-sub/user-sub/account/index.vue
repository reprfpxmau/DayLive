<template>
	<!-- 账号与安全：资料编辑（头像/昵称/性别/手机号） + 微信登录 + 退出登录 / 注销账号 -->
	<view class="dl-page ac">
		<view class="dl-pad">
			<!-- 头像：chooseAvatar 是微信当前唯一可用的头像选择能力 -->
			<view class="ava rise">
				<button class="ava__btn" open-type="chooseAvatar" @chooseavatar="onChooseAvatar">
					<image class="ava__img" :src="avatar" mode="aspectFill" />
				</button>
				<view class="ava__cam">
					<image class="ava__cam-img" src="/static/icons/icon-image.png" mode="aspectFit" />
				</view>
			</view>

			<view class="form dl-card rise rise-1">
				<!-- 昵称 -->
				<view class="row">
					<text class="row__label">昵称</text>
					<view class="dl-fill"></view>
					<input class="row__input" type="nickname" v-model="nickname" placeholder="请输入昵称"
						placeholder-class="ph" maxlength="20" />
					<image class="row__chev" src="/static/icons/icon-chevron.png" mode="aspectFit" />
				</view>
				<view class="dl-split"></view>

				<!-- 性别：保密 / 男 / 女 -->
				<view class="row">
					<text class="row__label">性别</text>
					<view class="dl-fill"></view>
					<view class="seg">
						<view v-for="g in genders" :key="g.value" class="seg__item"
							:class="{ 'seg__item--on': gender === g.value }" @tap="gender = g.value">
							<text>{{ g.label }}</text>
						</view>
					</view>
				</view>
				<view class="dl-split"></view>

				<!-- 手机号：跳绑定页，文案由 phoneMasked 判定 -->
				<view class="row" @tap="goBindPhone">
					<text class="row__label">手机号</text>
					<view class="dl-fill"></view>
					<text class="row__value" :class="{ 'row__value--muted': !phoneMasked }">{{ phoneMasked || '未绑定' }}</text>
					<image class="row__chev" src="/static/icons/icon-chevron.png" mode="aspectFit" />
				</view>
			</view>

			<view class="dl-btn dl-btn--block save rise rise-2"
				:class="saving ? 'dl-btn--disabled' : 'dl-btn--primary'" @tap="save">
				<text>{{ saving ? '保存中…' : '保存' }}</text>
			</view>

			<!-- 登录方式 -->
			<SectionHeader title="登录方式" />
			<view class="menu dl-card rise rise-3">
				<view class="menu__row">
					<image class="menu__icon" src="/static/icons/icon-heart.png" mode="aspectFit" />
					<text class="menu__label">微信登录</text>
					<view class="dl-fill"></view>
					<text class="menu__value">已绑定</text>
				</view>
			</view>

			<!-- 危险操作 -->
			<SectionHeader title="账号操作" />
			<view class="acts rise rise-4">
				<view class="act act--ghost" @tap="logoutConfirm = true">
					<text>退出登录</text>
				</view>
				<view class="act act--danger" @tap="deactivate">
					<text>注销账号</text>
				</view>
			</view>
		</view>

		<!-- 退出登录确认弹窗 -->
		<view v-if="logoutConfirm" class="mask" @tap="logoutConfirm = false">
			<view class="dialog" @tap.stop>
				<image class="dialog__img" src="/static/images/mascot.png" mode="aspectFit" />
				<text class="dialog__title">退出登录确认</text>
				<text class="dialog__desc">退出后将无法使用当前账号的所有功能，确定要退出吗？</text>
				<view class="dl-btn dl-btn--block dl-btn--primary dialog__ok" @tap="doLogout">
					<text>确定退出</text>
				</view>
				<view class="dl-btn dl-btn--block dialog__cancel" @tap="logoutConfirm = false">
					<text>取消</text>
				</view>
			</view>
		</view>
	</view>
</template>

<script>
	import SectionHeader from '@/components/common/SectionHeader.vue'
	import { useUserStore } from '@/store/modules/user'
	import * as userApi from '@/api/user'

	const DEFAULT_AVATAR = '/static/images/mascot-sm.png'

	export default {
		components: { SectionHeader },
		data() {
			return {
				nickname: '',
				gender: 0, // 后端 UserUpdateDTO 的 gender 是基本类型，不传即 0，所以始终提交
				avatar: DEFAULT_AVATAR,
				pickedAvatar: '', // 新选的本地临时路径；空表示没换头像
				phoneMasked: '',
				saving: false,
				logoutConfirm: false,
				genders: [
					{ value: 0, label: '保密' },
					{ value: 1, label: '男' },
					{ value: 2, label: '女' }
				]
			}
		},
		onShow() {
			this.fill()
		},
		methods: {
			/** 回填：用户信息来自 store 缓存，缓存为空则拉一次 */
			fill() {
				const store = useUserStore()
				const info = store.info || {}
				this.nickname = info.nickname || ''
				this.gender = typeof info.gender === 'number' ? info.gender : 0
				if (!this.pickedAvatar) this.avatar = info.avatar || DEFAULT_AVATAR
				this.phoneMasked = info.phoneMasked || ''
				if (!info.id && store.isLogin) {
					store.fetchInfo().then(() => this.fill()).catch(() => {})
				}
			},
			/** chooseAvatar 回调：detail.avatarUrl 是本地临时路径，需先上传才能入库 */
			onChooseAvatar(e) {
				const path = e && e.detail && e.detail.avatarUrl
				if (!path) return
				this.pickedAvatar = path
				this.avatar = path
			},
			goBindPhone() {
				uni.navigateTo({ url: '/pages-sub/user-sub/bind-phone/index' })
			},
			async save() {
				if (this.saving) return
				const nickname = (this.nickname || '').trim()
				if (!nickname) return uni.showToast({ title: '请输入昵称', icon: 'none' })
				if (nickname.length > 20) return uni.showToast({ title: '昵称最多 20 个字', icon: 'none' })

				this.saving = true
				uni.showLoading({ title: '保存中', mask: true })
				try {
					let avatarUrl = this.pickedAvatar ? await this.uploadAvatar(this.pickedAvatar) : this.avatar
					if (avatarUrl === DEFAULT_AVATAR) avatarUrl = '' // 占位图不入库

					const store = useUserStore()
					await store.updateInfo({ nickname, avatarUrl, gender: this.gender })
					await store.fetchInfo().catch(() => {}) // 后端返回 VO 用 avatar 字段，拉一次保证回显正确
					this.pickedAvatar = ''

					uni.hideLoading()
					uni.showToast({ title: '已保存', icon: 'success' })
				} catch (e) {
					uni.hideLoading()
					uni.showToast({ title: (e && e.message) || '保存失败，请稍后重试', icon: 'none' })
				} finally {
					this.saving = false
				}
			},
			/** 上传头像：本地临时路径 → 永久 URL（后端 POST /api/user/avatar） */
			async uploadAvatar(filePath) {
				let res
				try {
					res = await userApi.uploadAvatar(filePath)
				} catch (e) {
					const msg = e && e.message
					throw new Error(msg && msg !== '上传响应解析失败' ? msg : '头像上传失败，请稍后重试')
				}
				const url = typeof res === 'string' ? res : res && (res.url || res.avatarUrl || res.avatar)
				if (!url) throw new Error('头像上传失败，请稍后重试')
				return url
			},
			doLogout() {
				this.logoutConfirm = false
				useUserStore().logout().then(() => uni.reLaunch({ url: '/pages/login/index' }))
			},
			deactivate() {
				uni.showModal({
					title: '注销账号',
					content: '注销将永久删除全部日记与记忆，且不可恢复。确认要继续吗？',
					confirmText: '联系客服',
					confirmColor: '#D9534F',
					success: () => {
						uni.showToast({ title: '请在意见反馈中提交注销申请', icon: 'none' })
					}
				})
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
