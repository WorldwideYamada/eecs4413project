const FIELDS = [
  ['street', 'Street'],
  ['city', 'City'],
  ['province', 'Province'],
  ['country', 'Country'],
  ['zip', 'Zip'],
  ['phone', 'Phone'],
]

export default function AddressFields({ value = {}, onChange }) {
  return (
    <div className="two-col">
      {FIELDS.map(([key, label]) => (
        <label key={key}>
          {label}
          <input
            value={value[key] || ''}
            onChange={(e) => onChange(key, e.target.value)}
          />
        </label>
      ))}
    </div>
  )
}

export function emptyAddress() {
  return {
    street: '',
    city: '',
    province: '',
    country: 'Canada',
    zip: '',
    phone: '',
  }
}
