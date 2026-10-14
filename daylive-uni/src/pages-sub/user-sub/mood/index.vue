<template>
	<!-- 心情统计：周/月/年分段切换 → 每日记录折线图 → 心情分布环形图 → AI 心情小结 -->
	<view class="dl-page mood">
		<view class="dl-pad">
			<!-- 分段控件 -->
			<view class="seg rise">
				<view v-for="s in segs" :key="s.id" class="seg__item" :class="{ 'seg__item--on': mode === s.id }"
					@tap="mode = s.id">
					<text class="seg__t">{{ s.label }}</text>
				</view>
			</view>
			<text class="range rise rise-1">{{ cur.range }}</text>

			<!-- 卡片① 每日记录篇数：折线图 -->
			<SectionHeader title="每日记录篇数" />
			<view class="dl-card chartcard rise">
				<view class="chart">
					<view class="chart__grid" style="top: 24rpx"></view>
					<view class="chart__grid" style="top: 120rpx"></view>
					<view class="chart__grid" style="top: 216rpx"></view>
					<view v-for="(s, i) in segments" :key="'s' + i" class="chart__seg" :style="s"></view>
					<view class="chart__cols">
						<view v-for="(d, i) in dots" :key="'d' + i" class="chart__col">
							<view class="chart__dot" :style="d"></view>
						</view>
					</view>
				</view>
				<view class="chartlbl">
					<text v-for="(l, i) in cur.labels" :key="i" class="chartlbl__t">{{ l }}</text>
				</view>
			</view>

			<!-- 卡片② 心情分布：环形图 -->
			<SectionHeader title="心情分布" />
			<view class="dl-card donutcard rise">
				<view class="donut" :style="{ background: donutBg }">
					<view class="donut__hole">
						<text class="donut__big">{{ cur.centerBig }}</text>
						<text class="donut__small">{{ cur.centerSmall }}</text>
					</view>
				</view>
				<view class="legend">
					<view v-for="d in cur.donut" :key="d.name" class="legend__row">
						<view class="legend__dot" :style="{ background: d.color }"></view>
						<text class="legend__name">{{ d.name }}</text>
						<text class="legend__pct">{{ d.pct }}%</text>
					</view>
				</view>
			</view>

			<!-- 卡片③ 心情小结 -->
			<SectionHeader :title="cur.sectionTitle" />
			<view class="dl-card sum rise">
				<view class="sum__head">
					<view class="dl-tile sum__tile">
						<image class="dl-tile__img" src="/static/icons/icon-quote.png" mode="aspectFit" />
					</view>
					<text class="sum__t">{{ cur.summary }}</text>
				</view>
				<text class="sum__note">AI 生成，仅供参考</text>
			</view>
		</view>
	</view>
</template>

<script>
	import SectionHeader from '@/components/common/SectionHeader.vue'

	/** 图形基准尺寸（rpx）：折线图画布 620 × 240，上下各留 16 的安全边距 */
	const PLOT_W = 620
	const PLOT_H = 240
	const PAD_Y = 16

	export default {
		components: { SectionHeader },
		data() {
			return {
				mode: 'week',
				segs: [
					{ id: 'week', label: '周' },
					{ id: 'month', label: '月' },
					{ id: 'year', label: '年' }
				],
				sets: {
					week: {
						range: '9月15日 - 9月21日',
						sectionTitle: '本周心情小结',
						labels: ['一', '二', '三', '四', '五', '六', '日'],
						chart: [2, 4, 3, 6, 5, 7, 4],
						centerBig: '7 天',
						centerSmall: '记录',
						donut: [
							{ name: '开心', pct: 40, color: '#E9B62C' },
							{ name: '平静', pct: 25, color: '#7FBF9E' },
							{ name: '焦虑', pct: 15, color: '#E9975B' },
							{ name: '疲惫', pct: 12, color: '#8FAFD1' },
							{ name: '难过', pct: 8, color: '#B0A2C4' }
						],
						summary: '本周整体情绪偏暖，开心的时刻多了起来。有点压力，但你已经把节奏调回来了，继续保持～'
					},
					month: {
						range: '9月1日 - 9月21日',
						sectionTitle: '本月心情小结',
						labels: ['1', '4', '8', '12', '16', '19', '21'],
						chart: [3, 5, 4, 6, 4, 7, 6],
						centerBig: '21 天',
						centerSmall: '记录',
						donut: [
							{ name: '开心', pct: 34, color: '#E9B62C' },
							{ name: '平静', pct: 28, color: '#7FBF9E' },
							{ name: '焦虑', pct: 14, color: '#E9975B' },
							{ name: '疲惫', pct: 14, color: '#8FAFD1' },
							{ name: '难过', pct: 10, color: '#B0A2C4' }
						],
						summary: '这个月记录了 21 天，开心的时刻占了三成多，整体节奏平稳，偶尔的小疲惫也都被好好接住了。'
					},
					year: {
						range: '2025年1月 - 9月',
						sectionTitle: '今年心情小结',
						labels: ['3月', '4月', '5月', '6月', '7月', '8月', '9月'],
						chart: [12, 18, 15, 22, 19, 26, 24],
						centerBig: '9 个月',
						centerSmall: '记录',
						donut: [
							{ name: '开心', pct: 38, color: '#E9B62C' },
							{ name: '平静', pct: 26, color: '#7FBF9E' },
							{ name: '焦虑', pct: 13, color: '#E9975B' },
							{ name: '疲惫', pct: 13, color: '#8FAFD1' },
							{ name: '难过', pct: 10, color: '#B0A2C4' }
						],
						summary: '今年整体情绪偏暖，记录越来越稳定，忙碌低谷也能很快走出来。看见自己的坚持，也记得给自己留一点休息。'
					}
				}
			}
		},
		computed: {
			cur() {
				return this.sets[this.mode]
			},
			dots() {
				return this.points().map((p) => `top:${p.y - 8}rpx;`)
			},
			segments() {
				const pts = this.points()
				const out = []
				for (let i = 0; i < pts.length - 1; i++) {
					const a = pts[i]
					const b = pts[i + 1]
					const dx = b.x - a.x
					const dy = b.y - a.y
					const len = Math.sqrt(dx * dx + dy * dy)
					const deg = Math.atan2(dy, dx) * 180 / Math.PI
					out.push(`left:${a.x}rpx;top:${a.y - 3}rpx;width:${len}rpx;transform:rotate(${deg}deg);`)
				}
				return out
			},
			donutBg() {
				const list = this.cur.donut
				let acc = 0
				const stops = list.map((d) => {
					const start = acc
					acc += d.pct
					return `${d.color} ${start}% ${acc}%`
				})
				return `conic-gradient(${stops.join(', ')})`
			}
		},
		methods: {
			// 依据 620 × 240 的画布算出 7 个点的坐标
			points() {
				const vals = this.cur.chart
				const maxV = Math.max.apply(null, vals)
				const colW = PLOT_W / vals.length
				return vals.map((v, i) => ({
					x: colW * (i + 0.5),
					y: PAD_Y + (PLOT_H - PAD_Y * 2) * (1 - v / maxV)
				}))
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
