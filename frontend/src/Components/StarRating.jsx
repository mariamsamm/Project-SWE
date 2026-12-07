import "./StarRating.css"

const DEFAULT_LABELS = ["Very Poor", "Poor", "Average", "Good", "Excellent"]

/**
 * 1-5 stars. Clickable when `onChange` is given, otherwise read-only.
 * `labels` comes from the form's ratingScale ("Very Poor" ... "Excellent").
 */
function StarRating({ value, onChange, labels = DEFAULT_LABELS, name, invalid = false }) {
  const readOnly = !onChange
  const label = value ? labels[Math.round(value) - 1] : null

  if (readOnly) {
    return (
      <span className="stars stars--read" aria-label={value ? `${value} of 5 stars` : "Not rated"}>
        {[1, 2, 3, 4, 5].map((star) => (
          <span key={star} className={star <= Math.round(value ?? 0) ? "stars__star is-on" : "stars__star"} aria-hidden="true">
            ★
          </span>
        ))}
        {label && <span className="stars__label">{label}</span>}
      </span>
    )
  }

  return (
    <div className={invalid ? "stars stars--invalid" : "stars"} role="radiogroup" aria-label={name}>
      {[1, 2, 3, 4, 5].map((star) => (
        <button
          key={star}
          type="button"
          role="radio"
          aria-checked={value === star}
          aria-label={`${star} – ${labels[star - 1]}`}
          className={star <= (value ?? 0) ? "stars__star is-on" : "stars__star"}
          onClick={() => onChange(star)}
        >
          ★
        </button>
      ))}
      <span className="stars__label">{label ?? "Choose a rating"}</span>
    </div>
  )
}

export default StarRating
