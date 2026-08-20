import type { FormRules } from 'element-plus'
import type { FieldConfig, ValidationRule } from '@/types/common'

const mobilePhone = /^1[3-9]\d{9}$/
const landlinePhone = /^0\d{2,3}-?\d{7,8}$/
const isEmpty = (value: unknown) => value === '' || value === null || value === undefined

export const hasAllowedPrecision = (value: unknown, precision: number) => {
  const number = Number(value)
  if (!Number.isFinite(number)) return false
  const scaled = number * 10 ** precision
  return Math.abs(scaled - Math.round(scaled)) < 1e-8
}

const validateRule = (rule: ValidationRule, value: unknown, values: Record<string, unknown>) => {
  if (rule.kind === 'required') return isEmpty(value) ? rule.message : undefined
  if (isEmpty(value)) return undefined
  if (rule.kind === 'positive') {
    const number = Number(value)
    return !Number.isFinite(number) || number < rule.min || (rule.precision !== undefined && !hasAllowedPrecision(value, rule.precision)) ? rule.message : undefined
  }
  if (rule.kind === 'range') {
    const number = Number(value)
    return !Number.isFinite(number) || number < rule.min || number > rule.max ? rule.message : undefined
  }
  if (rule.kind === 'phone') return mobilePhone.test(String(value)) || landlinePhone.test(String(value)) ? undefined : rule.message
  const other = values[rule.otherKey]
  return !isEmpty(other) && String(value) < String(other) ? rule.message : undefined
}

export const validateFieldValue = (field: FieldConfig, value: unknown, values: Record<string, unknown>) => {
  if (field.required && isEmpty(value)) return `请填写${field.label}`
  for (const rule of field.validation ?? []) {
    const message = validateRule(rule, value, values)
    if (message) return message
  }
  if (!isEmpty(value) && field.type === 'select' && field.options?.length && !field.options.some((option) => option.value === value)) return '状态不在允许范围内'
  return undefined
}

export const validateFormValues = (fields: FieldConfig[], values: Record<string, unknown>) => Object.fromEntries(
  fields.flatMap((field) => {
    const message = validateFieldValue(field, values[field.key], values)
    return message ? [[field.key, message]] : []
  }),
)

export const toFormRules = (fields: FieldConfig[], values?: Record<string, unknown>): FormRules => Object.fromEntries(fields.map((field) => [field.key, [{
  trigger: field.type === 'select' ? 'change' : 'blur',
  validator: (_rule: unknown, value: unknown, callback: (error?: Error) => void, source: Record<string, unknown>) => {
    const message = validateFieldValue(field, value, values ?? source)
    callback(message ? new Error(message) : undefined)
  },
}]]))
