<template>
	<view class="dl-page dl-flex-page">
		<NavBar align="left">
			<text class="nav-t">我的</text>
			<template #right>
				<view class="nav-gear" @tap="go('/pages-sub/user-sub/settings/index')">
					<image class="nav-gear__img" src="/static/icons/icon-reset.png" mode="aspectFit" />
				</view>
			</template>
		</NavBar>

		<scroll-view class="dl-scroll" scroll-y>
		<view class="dl-pad dl-tab-page">
			<!-- 用户信息：点击进入账号与安全（资料编辑在那里） -->
			<view class="me rise" @tap="goAccount">
				<view class="me__ava">
					<image class="me__ava-img" :src="avatar" mode="aspectFill" />
				</view>
				<view class="me__txt">
					<text class="me__name">{{ nickname }}</text>
					<text class="me__note">记录生活，遇见更好的自己</text>
				</view>
				<image class="me__chev" src="/static/icons/icon-chevron.png" mode="aspectFit" />
			</view>

			<!-- 连续记录 -->
			<view class="streak rise rise-1">
				<image class="streak__icon" src="/static/icons/icon-heart.png" mode="aspectFit" />
				<text class="streak__t">连续记录 {{ overview.currentStreak }} 天</text>
			</view>

			<!-- 统计 -->
			<view class="stats dl-card rise rise-2">
				<view v-for="(s, i) in stats" :key="s.label" class="stats__item">
					<text class="stats__num">{{ s.value }}</text>
					<text class="stats__label">{{ s.label }}</text>
					<view v-if="i < stats.length - 1" class="stats__sep"></view>
				</view>
			</view>

			<!-- 菜单 -->
			<view class="menu dl-card rise rise-3">
				<view v-for="(it, i) in menus" :key="it.label" class="menu__row" @tap="go(it.url)">
					<image class="menu__icon" :src="it.icon" mode="aspectFit" />
					<text class="menu__label">{{ it.label }}</text>
					<view class="dl-fill"></view>
					<text v-if="it.value" class="menu__value">{{ it.value }}</text>
					<image class="menu__chev" src="/static/icons/icon-chevron.png" mode="aspectFit" />
					<view v-if="i < menus.length - 1" class="menu__line"></view>
				</view>
			</view>

			<view class="ver">
				<text class="ver__t">DayLive · AI 日记 v1.0.0</text>
			</view>
		</view>
		</scroll-view>
	</view>
</template>

<script>
	import NavBar from '@/components/common/NavBar.vue'
	import { useUserStore } from '@/store/modules/user'
	import * as userApi from '@/api/user'

	export default {
		components: { NavBar },
		data() {
			return {
				overview: { diaryCount: 0, currentStreak: 0, totalWordCount: 0, memoryCount: 0 }
			}
		},
		computed: {
			userInfo() {
				return useUserStore().info || {}
			},
			nickname() {
				return this.userInfo.nickname || '微信用户'
			},
			avatar() {
				return this.userInfo.avatar || '/static/images/mascot-sm.png'
			},
			stats() {
				return [
					{ value: this.overview.diaryCount, label: '日记数量' },
					{ value: this.overview.currentStreak, label: '连续天数' },
					{ value: this.overview.totalWordCount, label: '总字数' }
				]
			},
			menus() {
				return [
					{ label: '心情统计', icon: '/static/icons/icon-chart.png', url: '/pages-sub/user-sub/mood/index' },
					{ label: '记忆管理', icon: '/static/icons/icon-memory.png', value: `${this.overview.memoryCount} 条`, url: '/pages-sub/user-sub/memory/index' },
					{ label: '数据导出', icon: '/static/icons/icon-export.png', url: '/pages-sub/user-sub/data-export/index' },
					{ label: '回收站', icon: '/static/icons/icon-trash.png', url: '/pages-sub/diary-sub/recycle/index' },
					{ label: '用户相关', icon: '/static/icons/icon-lock.png', url: '/pages-sub/user-sub/privacy/index' },
					{ label: '账号与安全', icon: '/static/icons/icon-doc.png', url: '/pages-sub/user-sub/account/index' },
					{ label: '设置', icon: '/static/icons/icon-bell.png', url: '/pages-sub/user-sub/settings/index' }
				]
			}
		},
		onShow() {
			// 从账号与安全返回时刷新，保证昵称头像即时更新
			const store = useUserStore()
			if (store.isLogin) store.fetchInfo().catch(() => {})
			this.loadOverview()
		},
		methods: {
			/** 统计概览：日记数 / 连续打卡 / 总字数 / 记忆条数 */
			async loadOverview() {
				if (!useUserStore().isLogin) return
				try {
					const data = await userApi.getStatsOverview()
					if (data) this.overview = Object.assign({}, this.overview, data)
				} catch (e) {
					/* 概览失败不阻塞页面，保留上一次的值 */
				}
			},
			goAccount() {
				this.go('/pages-sub/user-sub/account/index')
			},
			go(url) {
				uni.navigateTo({ url })
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
