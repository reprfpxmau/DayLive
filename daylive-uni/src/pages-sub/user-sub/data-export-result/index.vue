<template>
	<!-- 导出结果：展示导出文件信息，支持下载与查看内容 -->
	<view class="dl-page rs">
		<view class="dl-pad">
			<view class="hero rise">
				<image class="hero__img" src="/static/images/mascot.png" mode="aspectFit" />
				<view class="hero__badge">
					<text class="hero__tick">✓</text>
				</view>
			</view>

			<text class="rs__title rise rise-1">导出完成</text>
			<text class="rs__desc rise rise-2">您的个人数据已成功导出，文件有效期为 7 天，请及时下载保存。</text>

			<view class="dl-card info rise rise-3">
				<view class="info__row">
					<text class="info__label">文件名称</text>
					<text class="info__value">{{ fileName }}</text>
				</view>
				<view class="dl-split"></view>
				<view class="info__row">
					<text class="info__label">文件大小</text>
					<text class="info__value">{{ fileSize }}</text>
				</view>
				<view class="dl-split"></view>
				<view class="info__row">
					<text class="info__label">导出时间</text>
					<text class="info__value">{{ exportTime }}</text>
				</view>
			</view>

			<view class="btns rise rise-4">
				<view class="dl-btn dl-btn--block dl-btn--primary" @tap="download">
					<text>{{ downloading ? '下载中…' : '下载文件' }}</text>
				</view>
				<view class="dl-btn dl-btn--block view" @tap="viewContent">
					<text>查看导出内容</text>
				</view>
			</view>

			<view class="note">
				<text class="note__t">导出文件仅本人可下载，链接过期后需重新申请</text>
			</view>
		</view>
	</view>
</template>

<script>
	import * as userApi from '@/api/user'

	export default {
		data() {
			return {
				taskId: '',
				fileName: 'AI日记_个人数据.zip',
				fileSize: '—',
				exportTime: '—',
				fileUrl: '',
				downloading: false
			}
		},
		onLoad(options) {
			this.taskId = (options && options.taskId) || ''
			if (options && options.data) {
				try {
					this.apply(JSON.parse(decodeURIComponent(options.data)))
				} catch (e) {
					/* 参数异常时再拉一次接口 */
				}
			}
			if (this.taskId && this.fileSize === '—') this.load()
		},
		methods: {
			async load() {
				try {
					const res = await userApi.getDataExport(this.taskId)
					this.apply(res)
				} catch (e) {
					uni.showToast({ title: (e && e.message) || '获取导出信息失败', icon: 'none' })
				}
			},
			apply(res) {
				if (!res) return
				this.fileUrl = res.fileUrl || res.url || res.downloadUrl || ''
				this.fileName = res.fileName || res.name || this.fileName
				this.fileSize = res.fileSize || res.size || this.fileSize
				this.exportTime = res.finishAt || res.createAt || this.exportTime
			},
			download() {
				if (!this.fileUrl) {
					return uni.showToast({ title: '下载链接尚未生成，请稍后重试', icon: 'none' })
				}
				if (this.downloading) return
				this.downloading = true
				uni.showLoading({ title: '下载中', mask: true })
				uni.downloadFile({
					url: this.fileUrl,
					success: (res) => {
						uni.hideLoading()
						this.downloading = false
						if (res.statusCode !== 200) {
							return uni.showToast({ title: '下载失败，请稍后重试', icon: 'none' })
						}
						uni.openDocument({
							filePath: res.tempFilePath,
							showMenu: true,
							fail: () => uni.showToast({ title: '已下载，请在小程序文件中查看', icon: 'none' })
						})
					},
					fail: () => {
						uni.hideLoading()
						this.downloading = false
						uni.showToast({ title: '下载失败，请检查网络', icon: 'none' })
					}
				})
			},
			viewContent() {
				uni.navigateTo({ url: '/pages-sub/user-sub/data-export/index' })
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
