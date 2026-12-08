/**
 * 三条主路线的公开口径（07 功能描述文档 F2）。
 *
 * 为什么写在这里而不是读 `/api/route/recommendations`：那张表还是 v1 的
 * 「亲子轻松游 / 历史人文游 / 夜游古城」，讲的是另一座山，与梧桐山数据完全无关。
 * 首页与路线页共用这份常量，保证两处说法一致；真实里程在 /start 选定入口后由后端按图重算。
 */

export interface TrailBrief {
  key: 'SUMMIT' | 'HALF' | 'LEISURE'
  name: string
  /** 里程与用时（北大门口径）。第三条为缓坡线，不给具体数字。 */
  meta: string
  level: string
  /** 一句话说给谁听。 */
  fit: string
  desc: string
}

export const TRAILS: TrailBrief[] = [
  {
    key: 'SUMMIT',
    name: '登顶·大梧桐',
    meta: '5.8 km · 约 133 分钟',
    level: '中等',
    fit: '想站上深圳最高峰，体力尚可',
    desc: '北大门上，经凤凰台、蝴蝶谷到好汉坡广场，最后 1180 级石阶登顶。全程以石阶为主，下降对膝盖压力大，下撤可改走碧桐道。',
  },
  {
    key: 'HALF',
    name: '半程·好汉坡广场折返',
    meta: '4.6 km · 约 98 分钟',
    level: '轻松',
    fit: '带老人小孩，走到广场就回',
    desc: '走到好汉坡广场即折返。广场有补给点和公厕，是全程最稳的撤退点，也是带家人上山的上限。',
  },
  {
    key: 'LEISURE',
    name: '轻松看景·恩上',
    meta: '缓坡水景线',
    level: '休闲',
    fit: '只想散步看景，不追高度',
    desc: '从恩上入口进，缓坡、水塘与草甸为主，几乎不爬升。适合只想走走看看、不追求登顶的半天行程。',
  },
]
