<template>
	<view class="dl-page dl-tab-page">
		<NavBar align="left">
			<view class="me">
				<view class="me__ava">
					<image class="me__ava-img" src="/static/images/mascot-sm.png" mode="aspectFit" />
				</view>
				<view class="me__txt">
					<text class="me__name">小太阳</text>
					<text class="me__note">生活很美好，值得期待</text>
				</view>
			</view>
		</NavBar>

		<view class="dl-pad">
			<!-- 记录统计 -->
			<view class="stats dl-card rise">
				<view v-for="(s, i) in stats" :key="s.label" class="stats__item">
					<text class="stats__num">{{ s.value }}</text>
					<text class="stats__label">{{ s.label }}</text>
					<view v-if="i < stats.length - 1" class="stats__sep"></view>
				</view>
			</view>

			<!-- 记录成长条 -->
			<view class="streak rise rise-1" @tap="goMood">
				<view class="streak__left">
					<image class="streak__icon" src="/static/icons/icon-heart.png" mode="aspectFit" />
					<text class="streak__t">已连续记录 7 天，再坚持 1 天就满一周啦</text>
				</view>
				<image class="streak__chev" src="/static/icons/icon-chevron.png" mode="aspectFit" />
			</view>

			<!-- 第一组：记录与数据 -->
			<view class="menu dl-card rise rise-2">
				<view v-for="(it, i) in menuA" :key="it.label" class="menu__row" @tap="go(it)">
					<view class="dl-tile menu__tile">
						<image class="dl-tile__img" :src="it.icon" mode="aspectFit" />
					</view>
					<text class="menu__label">{{ it.label }}</text>
					<text v-if="it.value" class="menu__value">{{ it.value }}</text>
					<image class="menu__chev" src="/static/icons/icon-chevron.png" mode="aspectFit" />
					<view v-if="i < menuA.length - 1" class="menu__line"></view>
				</view>
			</view>

			<!-- 第二组：提醒与合规 -->
			<view class="menu dl-card rise rise-3">
				<view v-for="(it, i) in menuB" :key="it.label" class="menu__row" @tap="go(it)">
					<view class="dl-tile dl-tile--plain menu__tile">
						<image class="dl-tile__img" :src="it.icon" mode="aspectFit" />
					</view>
					<text class="menu__label">{{ it.label }}</text>
					<text v-if="it.value" class="menu__value">{{ it.value }}</text>
					<image class="menu__chev" src="/static/icons/icon-chevron.png" mode="aspectFit" />
					<view v-if="i < menuB.length - 1" class="menu__line"></view>
				</view>
			</view>

			<view class="logout rise rise-4">
				<view class="dl-btn dl-btn--ghost" @tap="logout">
					<text>退出登录</text>
				</view>
				<view class="logout__danger" @tap="deactivate">
					<text class="logout__danger-t">注销账号</text>
				</view>
			</view>

			<view class="ver">
				<text class="ver__t">DayLive · AI 日记 v1.0.0</text>
			</view>
		</view>
	</view>
</template>

<script>
	import NavBar from '@/components/common/NavBar.vue'

	export default {
		components: { NavBar },
		data() {
			return {
				stats: [
					{ value: 32, label: '日记数量' },
					{ value: 18, label: '记录天数' },
					{ value: 7, label: '连续天数' }
				],
				menuA: [
					{ id: 'mood', label: '心情统计', icon: '/static/icons/icon-chart.png', url: '/pages-sub/user-sub/mood/index' },
					{ id: 'memory', label: '记忆管理', icon: '/static/icons/icon-memory.png', value: '12 条', url: '/pages-sub/user-sub/memory/index' },
					{ id: 'recycle', label: '回收站', icon: '/static/icons/icon-trash.png', value: '2 篇', url: '/pages-sub/diary-sub/recycle/index' },
					{ id: 'export', label: '数据导出', icon: '/static/icons/icon-export.png', url: '/pages-sub/user-sub/data-export/index' }
				],
				menuB: [
					{ id: 'notify', label: '订阅提醒', icon: '/static/icons/icon-bell.png', value: '21:00', url: '/pages-sub/user-sub/settings/index' },
					{ id: 'privacy', label: '隐私设置', icon: '/static/icons/icon-lock.png', url: '/pages-sub/user-sub/agreement/privacy' },
					{ id: 'terms', label: '用户协议', icon: '/static/icons/icon-doc.png', url: '/pages-sub/user-sub/agreement/user-terms' },
					{ id: 'feedback', label: '意见反馈', icon: '/static/icons/icon-feedback.png', url: '/pages-sub/feedback/index' }
				]
			}
		},
		methods: {
			go(it) {
				uni.navigateTo({ url: it.url })
			},
			goMood() {
				uni.navigateTo({ url: '/pages-sub/user-sub/mood/index' })
			},
			logout() {
				uni.showModal({
					title: '退出登录',
					content: '退出后本地缓存会保留，下次登录可直接继续记录。',
					confirmText: '退出',
					confirmColor: '#E0B22E',
					success: (res) => {
						if (res.confirm) uni.reLaunch({ url: '/pages/login/index' })
					}
				})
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
