// Copyright (c) 2026 Rain的Java大神之路
import { describe, expect, it } from 'vitest'
import { formatFen, multiplyFen, parseFen, subtractFen, yuanToFen } from './money'

describe('整数分金额格式化', () => {
  it('补齐角分并添加千分位', () => {
    expect(formatFen('0')).toBe('0.00')
    expect(formatFen('5')).toBe('0.05')
    expect(formatFen('123456789')).toBe('1,234,567.89')
  })

  it('使用 BigInt 处理超过安全整数范围的金额', () => {
    expect(formatFen('900719925474099312345')).toBe('9,007,199,254,740,993,123.45')
    expect(multiplyFen('9007199254740993', 3)).toBe('27021597764222979')
  })

  it('支持负数展示与精确减法', () => {
    expect(formatFen('-105')).toBe('-1.05')
    expect(subtractFen('10000', '2599')).toBe('7401')
  })

  it('拒绝非整数分字符串和非法数量', () => {
    expect(() => parseFen('12.34')).toThrow('整数分')
    expect(() => multiplyFen('100', 0)).toThrow('正整数')
  })
})

describe('元输入转换为分字符串', () => {
  it('不经过浮点数运算', () => {
    expect(yuanToFen('0.1')).toBe('10')
    expect(yuanToFen('12')).toBe('1200')
    expect(yuanToFen('12.34')).toBe('1234')
    expect(yuanToFen('9007199254740993.01')).toBe('900719925474099301')
  })

  it('拒绝负数与超过两位小数的输入', () => {
    expect(() => yuanToFen('-1.00')).toThrow()
    expect(() => yuanToFen('1.001')).toThrow()
  })
})
