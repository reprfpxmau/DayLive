/**
 * 日期工具：格式化 / 04:00 日切归属日 / 相对文案 / 日历数据
 * 日切规则（大纲 5.2）：04:00 之前算「昨天」，04:00 及之后算「今天」
 */

const DAY_START_HOUR = 4 // 日切点
export const WEEK_CN = ['日', '一', '二', '三', '四', '五', '六']

export function pad(n) {
	return n < 10 ? '0' + n : '' + n
}

/** 把任意入参归一为 Date（支持 Date / 时间戳 / 'YYYY-MM-DD HH:mm:ss' / 'YYYY-MM-DD'） */
export function toDate(input) {
	if (!input) return new Date()
	if (input instanceof Date) return input
	if (typeof input === 'number') return new Date(input)
	const s = String(input).replace(/-/g, '/') // iOS 不支持 'YYYY-MM-DD'
	return new Date(s)
}

/** 格式化为 'YYYY-MM-DD' */
export function formatDate(input) {
	const d = toDate(input)
	return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

/** 格式化为 'HH:mm' */
export function formatTime(input) {
	const d = toDate(input)
	return `${pad(d.getHours())}:${pad(d.getMinutes())}`
}

/** 格式化为 'YYYY-MM-DD HH:mm' */
export function formatDateTime(input) {
	return `${formatDate(input)} ${formatTime(input)}`
}

/**
 * 按 04:00 日切计算归属日期
 * @param {*} input 消息创建时间
 * @returns {string} belong_date（'YYYY-MM-DD'）
 */
export function belongDate(input) {
	const d = toDate(input)
	if (d.getHours() < DAY_START_HOUR) d.setDate(d.getDate() - 1)
	return formatDate(d)
}

/** 今天（按日切口径）的归属日 */
export function today() {
	return belongDate(new Date())
}

/** 加/减天数，返回 'YYYY-MM-DD' */
export function addDays(input, n) {
	const d = toDate(input)
	d.setDate(d.getDate() + n)
	return formatDate(d)
}

/**
 * 日期相对文案：今天 / 昨天 / 更早的具体日期
 * @param {string} dateStr 'YYYY-MM-DD'
 */
export function dayLabel(dateStr) {
	const t = today()
	if (dateStr === t) return '今天'
	if (dateStr === addDays(t, -1)) return '昨天'
	const d = toDate(dateStr)
	return `${d.getMonth() + 1}月${d.getDate()}日`
}

/** 带星期的完整文案：'6月1日 周日' */
export function dayLabelWithWeek(dateStr) {
	const d = toDate(dateStr)
	return `${d.getMonth() + 1}月${d.getDate()}日 周${WEEK_CN[d.getDay()]}`
}

/** 聊天时间分隔文案：今天显示 HH:mm，更早显示 'M月D日 HH:mm' */
export function messageTimeLabel(input) {
	const dateStr = formatDate(input)
	const time = formatTime(input)
	return dateStr === today() ? time : `${dayLabel(dateStr)} ${time}`
}

/** 两条消息是否超过 5 分钟（用于插入时间分隔条） */
export function needTimeDivider(prev, curr) {
	if (!prev) return true
	return toDate(curr).getTime() - toDate(prev).getTime() > 5 * 60 * 1000
}

/**
 * 生成某月的日历数据（含首尾补齐格）
 * @returns {Array<{date:string, day:number, inMonth:boolean, isToday:boolean}>}
 */
export function buildCalendar(year, month) {
	const first = new Date(year, month - 1, 1)
	const startOffset = first.getDay()
	const daysInMonth = new Date(year, month, 0).getDate()
	const t = today()
	const cells = []
	for (let i = 0; i < startOffset; i++) {
		const d = addDays(first, i - startOffset)
		cells.push({ date: d, day: toDate(d).getDate(), inMonth: false, isToday: d === t })
	}
	for (let i = 1; i <= daysInMonth; i++) {
		const d = formatDate(new Date(year, month - 1, i))
		cells.push({ date: d, day: i, inMonth: true, isToday: d === t })
	}
	while (cells.length % 7 !== 0) {
		const d = addDays(cells[cells.length - 1].date, 1)
		cells.push({ date: d, day: toDate(d).getDate(), inMonth: false, isToday: d === t })
	}
	return cells
}

/** 秒 → 'mm:ss'（录音时长展示） */
export function formatDuration(seconds) {
	const s = Math.max(0, Math.floor(seconds || 0))
	return `${pad(Math.floor(s / 60))}:${pad(s % 60)}`
}
