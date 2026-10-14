<template>
	<!-- 数据导出：选择导出格式与范围，生成可下载的文件并展示历史记录 -->
	<view class="dl-page exp">
		<view class="dl-pad">
			<!-- 顶部说明 -->
			<view class="dl-card dl-card--warm intro rise">
				<view class="intro__mark">
					<image class="intro__icon" src="/static/icons/icon-export.png" mode="aspectFit" />
				</view>
				<text class="intro__t">可导出全部日记与记忆，导出文件 7 天内有效，请及时下载</text>
			</view>

			<!-- 导出格式 -->
			<SectionHeader title="导出格式" />
			<view class="chips rise rise-1">
				<view v-for="f in formats" :key="f" class="dl-chip chips__item"
					:class="{ 'dl-chip--active': f === format }" @tap="format = f">
					<text>{{ f }}</text>
				</view>
			</view>

			<!-- 导出范围 -->
			<SectionHeader title="导出范围" />
			<view class="dl-card rise rise-2">
				<view v-for="(s, i) in scopes" :key="s.id" class="scope"
					:class="{ 'scope--line': i < scopes.length - 1 }" @tap="scope = s.id">
					<text class="scope__label">{{ s.name }}</text>
					<view class="radio" :class="{ 'radio--on': scope === s.id }">
						<text v-if="scope === s.id" class="radio__tick">✓</text>
					</view>
				</view>
			</view>

			<!-- 最近导出 -->
			<SectionHeader title="最近导出" />
			<view class="dl-card rise rise-3">
				<view v-for="(r, i) in records" :key="r.id" class="rec" :class="{ 'rec--line': i < records.length - 1 }">
					<view class="rec__txt">
						<text class="rec__name">{{ r.name }}</text>
						<text class="rec__meta">{{ r.time }}</text>
					</view>
					<view class="rec__btn" @tap="download(r)">
						<image class="rec__btn-icon" src="/static/icons/icon-export.png" mode="aspectFit" />
						<text>下载</text>
					</view>
				</view>
			</view>

			<view class="note">
				<text class="note__t">导出的为可读文本，不包含你的登录凭证</text>
			</view>
		</view>

		<!-- 底部固定栏 -->
		<view class="bar">
			<view class="dl-btn dl-btn--block" :class="generating ? 'dl-btn--disabled' : 'dl-btn--primary'" @tap="submit">
				<text>{{ generating ? '生成中…' : '申请导出' }}</text>
			</view>
		</view>
	</view>
</template>

<script>
	import SectionHeader from '@/components/common/SectionHeader.vue'

	export default {
		components: { SectionHeader },
		data() {
			return {
				formats: ['Markdown', 'PDF', 'JSON'],
				format: 'Markdown',
				scopes: [
					{ id: 'all', name: '全量数据（日记+记忆）' },
					{ id: 'diary', name: '仅日记数据' },
					{ id: 'memory', name: '仅记忆数据' }
				],
				scope: 'all',
				generating: false,
				records: [
					{ id: 1, name: 'daylive-2025-09-21.md', time: '2025-09-21 21:30' },
					{ id: 2, name: 'daylive-2025-09-01.json', time: '2025-09-01 09:12' }
				]
			}
		},
		methods: {
			submit() {
				if (this.generating) return
				this.generating = true
				setTimeout(() => {
					this.generating = false
					const ext = { Markdown: 'md', PDF: 'pdf', JSON: 'json' }[this.format] || 'md'
					this.records.unshift({
						id: Date.now(),
						name: `daylive-2025-09-21.${ext}`,
						time: '刚刚生成'
					})
					uni.showToast({ title: '导出文件已生成，请到最近导出中下载', icon: 'none' })
				}, 1500)
			},
			download(r) {
				uni.showToast({ title: `开始下载 ${r.name}`, icon: 'none' })
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
