/**
 * 路线展示数据（占位）。
 *
 * 正式取值见 api.yaml 的 `GET /api/route/tags` 与 `GET /api/route/recommendations`，
 * 本文件仅集中维护原型阶段的静态数据，避免列表页与详情页各自复制一份造成不一致。
 */

export interface RouteSpot {
  name: string
  desc: string
}

export interface RouteSummary {
  id: number
  name: string
  duration: string
  distance: string
  level: string
  desc: string
}

export interface RouteDetail extends RouteSummary {
  count: string
  spots: RouteSpot[]
}

export const routeTags = ['自然风光', '人文古迹', '亲子休闲', '深度探秘']

export const routes: RouteSummary[] = [
  {
    id: 1,
    name: '湖畔揽胜半日游',
    duration: '约 3 小时',
    distance: '4.2 km',
    level: '轻松',
    desc: '沿湖漫步，串联观景台、湿地栈道与日落打卡点，适合初次到访。',
  },
  {
    id: 2,
    name: '古城文化深度游',
    duration: '约 5 小时',
    distance: '6.8 km',
    level: '中等',
    desc: '穿越城门、古街与博物馆，一路聆听历史故事与建筑讲解。',
  },
  {
    id: 3,
    name: '亲子探秘一日游',
    duration: '约 6 小时',
    distance: '3.5 km',
    level: '轻松',
    desc: '自然课堂与互动体验结合，让孩子在游玩中认识动植物。',
  },
]

export const routeDetails: Record<number, RouteDetail> = {
  1: {
    id: 1,
    name: '湖畔揽胜半日游',
    duration: '约 3 小时',
    distance: '4.2 km',
    level: '轻松',
    desc: '沿湖漫步，串联观景台、湿地栈道与日落打卡点，适合初次到访。',
    count: '4 个讲解点',
    spots: [
      { name: '湖畔入口 · 景区概览', desc: '了解景区历史、游览须知与今日推荐路线。' },
      { name: '观景台 · 山水揽胜', desc: '最佳拍摄点，讲解周边山体与湖泊的形成。' },
      { name: '湿地栈道 · 生态观察', desc: '认识常见水鸟与湿地植物，亲子讲解重点。' },
      { name: '日落码头 · 游览收尾', desc: '当日游览总结与返程提示。' },
    ],
  },
  2: {
    id: 2,
    name: '古城文化深度游',
    duration: '约 5 小时',
    distance: '6.8 km',
    level: '中等',
    desc: '穿越城门、古街与博物馆，一路聆听历史故事与建筑讲解。',
    count: '5 个讲解点',
    spots: [
      { name: '南城门 · 古城入口', desc: '讲解城门形制与古城建城史。' },
      { name: '文庙 · 儒家文化', desc: '介绍文庙布局与科举典故。' },
      { name: '古街 · 市井生活', desc: '沿街商铺与老字号的历史沿革。' },
      { name: '博物馆 · 文物展陈', desc: '馆藏文物与景区考古发现。' },
      { name: '北城楼 · 全景收尾', desc: '登高俯瞰古城，讲解城市格局。' },
    ],
  },
  3: {
    id: 3,
    name: '亲子探秘一日游',
    duration: '约 6 小时',
    distance: '3.5 km',
    level: '轻松',
    desc: '自然课堂与互动体验结合，让孩子在游玩中认识动植物。',
    count: '4 个讲解点',
    spots: [
      { name: '自然课堂 · 开场互动', desc: '通过游戏认识景区动植物分布。' },
      { name: '植物园 · 认识花草', desc: '常见植物辨认与趣味冷知识。' },
      { name: '观鸟点 · 湿地观察', desc: '使用望远镜观察水鸟栖息。' },
      { name: '手工坊 · 收尾创作', desc: '制作植物标本，带走专属纪念。' },
    ],
  },
}
