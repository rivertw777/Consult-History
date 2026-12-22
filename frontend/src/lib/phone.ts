export function formatPhone(phone: string) {
  return phone
    .replace(/^(02|0\d{2})(\d{3,4})(\d{4})$/, '$1-$2-$3')
    .replace(/^(1\d{3})(\d{4})$/, '$1-$2')
}
