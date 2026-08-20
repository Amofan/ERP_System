export const formatMoney = (value: unknown) =>
  new Intl.NumberFormat('zh-CN', { style: 'currency', currency: 'CNY', minimumFractionDigits: 2 }).format(
    Number(value ?? 0),
  )

export const formatNumber = (value: unknown) => new Intl.NumberFormat('zh-CN').format(Number(value ?? 0))

export const downloadCsv = (filename: string, rows: Record<string, unknown>[]) => {
  if (!rows.length) return
  const headers = Object.keys(rows[0])
  const escapeCell = (value: unknown) => `"${String(value ?? '').replaceAll('\"', '\"\"')}"`
  const body = [headers.map(escapeCell).join(','), ...rows.map((row) => headers.map((key) => escapeCell(row[key])).join(','))]
  const blob = new Blob([`\uFEFF${body.join('\n')}`], { type: 'text/csv;charset=utf-8' })
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = `${filename}.csv`
  link.click()
  URL.revokeObjectURL(link.href)
}

export const downloadBlob = (filename: string, blob: Blob) => {
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = filename
  link.click()
  URL.revokeObjectURL(link.href)
}
