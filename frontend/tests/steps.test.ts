import { describe, expect, it } from 'vitest'
import { stepsCaption, stepsText } from '@/common/display'

/**
 * 步数展示口径单测（T-V2-25）。
 *
 * 步数只由后端给（估算或实采），前端不重算；这里锁的是「标注」与「文本格式」，
 * 保证行进页、成绩单、分享卡三处对同一份数据说法一致。
 */
describe('stepsCaption', () => {
  it('估算值必须标「（估算）」，不能让约数看起来像实测', () => {
    expect(stepsCaption('ESTIMATE')).toBe('步数（估算）')
  })

  it('设备实采不加修饰', () => {
    expect(stepsCaption('SENSOR')).toBe('步数')
    expect(stepsCaption('WECHAT')).toBe('步数')
  })

  it('来源缺失时按实采处理（不臆测为估算）', () => {
    expect(stepsCaption(null)).toBe('步数')
    expect(stepsCaption(undefined)).toBe('步数')
    expect(stepsCaption('')).toBe('步数')
  })
})

describe('stepsText', () => {
  it('正常值带「约」前缀', () => {
    expect(stepsText(7986)).toBe('约 7986')
  })

  it('小数按整数展示', () => {
    expect(stepsText(7986.4)).toBe('约 7986')
  })

  it('没有数据给「—」，不显示「约 0」或「NaN」', () => {
    expect(stepsText(0)).toBe('—')
    expect(stepsText(null)).toBe('—')
    expect(stepsText(undefined)).toBe('—')
    expect(stepsText(Number.NaN)).toBe('—')
    expect(stepsText(Number.POSITIVE_INFINITY)).toBe('—')
  })
})
