import React, { useEffect, useMemo, useState } from 'react'

const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080'

const weatherLabels = {
  0: ['Clear sky', '☀'],
  1: ['Mainly clear', '◔'],
  2: ['Partly cloudy', '◒'],
  3: ['Overcast', '☁'],
  45: ['Fog', '≋'],
  48: ['Rime fog', '≋'],
  51: ['Light drizzle', '⌁'],
  53: ['Drizzle', '⌁'],
  55: ['Heavy drizzle', '⌁'],
  61: ['Light rain', '☂'],
  63: ['Rain', '☂'],
  65: ['Heavy rain', '☂'],
  71: ['Light snow', '❄'],
  73: ['Snow', '❄'],
  75: ['Heavy snow', '❄'],
  80: ['Rain showers', '☂'],
  81: ['Rain showers', '☂'],
  82: ['Heavy showers', '☂'],
  95: ['Thunderstorm', 'ϟ'],
  96: ['Storm with hail', 'ϟ'],
  99: ['Storm with hail', 'ϟ'],
}

function formatDay(dateString, index) {
  if (index === 0) return 'Today'
  return new Intl.DateTimeFormat('en-US', { weekday: 'short' }).format(new Date(`${dateString}T12:00:00`))
}

function formatTime(value) {
  if (!value) return '—'
  return new Intl.DateTimeFormat('en-US', { hour: 'numeric', minute: '2-digit' }).format(new Date(value))
}

function App() {
  const [city, setCity] = useState('Lisbon')
  const [weather, setWeather] = useState(null)
  const [isLoading, setIsLoading] = useState(false)
  const [error, setError] = useState('')

  const loadWeather = async (requestedCity = city) => {
    const trimmedCity = requestedCity.trim()
    if (trimmedCity.length < 2) {
      setError('Enter at least two characters for a city.')
      return
    }

    setIsLoading(true)
    setError('')
    try {
      const response = await fetch(`${API_URL}/api/weather?city=${encodeURIComponent(trimmedCity)}`)
      const payload = await response.json()
      if (!response.ok || payload.message) {
        throw new Error(payload.message || 'Weather data could not be loaded.')
      }
      setWeather(payload)
      setCity(payload.location.name)
    } catch (requestError) {
      setError(requestError.message || 'The weather service is unavailable right now.')
    } finally {
      setIsLoading(false)
    }
  }

  useEffect(() => {
    loadWeather('Lisbon')
  }, [])

  const current = weather?.current
  const currentCondition = weatherLabels[current?.weather_code] || ['Weather data', '•']
  const days = weather?.daily?.time || []
  const feelsLike = Math.round(current?.apparent_temperature ?? 0)
  const temperature = Math.round(current?.temperature_2m ?? 0)
  const rainChance = current ? `${Math.round(weather.daily.precipitation_probability_max?.[0] ?? 0)}%` : '—'

  const updatedLabel = useMemo(() => {
    if (!current?.time) return 'Waiting for the latest reading'
    return `Updated ${formatTime(current.time)}`
  }, [current?.time])

  const handleSubmit = (event) => {
    event.preventDefault()
    loadWeather(city)
  }

  return (
    <main className="app-shell">
      <header className="topbar">
        <a className="brand" href="/" aria-label="Skyline Weather home">
          <span className="brand-mark" aria-hidden="true">✦</span>
          <span>Skyline</span>
        </a>
        <p className="topbar-note">A clearer look ahead</p>
      </header>

      <section className="hero" aria-labelledby="page-title">
        <div className="hero-copy">
          <p className="eyebrow">Local forecast</p>
          <h1 id="page-title">Find your weather window.</h1>
          <p className="hero-intro">A seven-day outlook with the details that help you plan the day, wherever you are.</p>
        </div>
        <form className="search-form" onSubmit={handleSubmit} noValidate>
          <label htmlFor="city-search">Search by city</label>
          <div className="search-row">
            <input
              id="city-search"
              name="city"
              type="search"
              value={city}
              onChange={(event) => setCity(event.target.value)}
              aria-describedby="search-hint search-error"
              aria-invalid={Boolean(error)}
              placeholder="Try Tokyo or Dublin"
              autoComplete="address-level2"
              required
            />
            <button type="submit" disabled={isLoading}>
              {isLoading ? 'Reading…' : 'Check weather'}
            </button>
          </div>
          <p className="search-hint" id="search-hint">Try a city name, then press Enter.</p>
          {error && <p className="form-error" id="search-error" role="alert">{error}</p>}
        </form>
      </section>

      {isLoading && !weather ? (
        <section className="state-card" aria-live="polite"><span className="spinner" aria-hidden="true" /> Reading the sky over {city}…</section>
      ) : weather ? (
        <>
          <section className="current-panel" aria-labelledby="current-heading">
            <div className="current-main">
              <div className="location-line">
                <span className="location-pin" aria-hidden="true">⌖</span>
                <span>{weather.location.name}, {weather.location.country}</span>
              </div>
              <p className="updated">{updatedLabel} · {weather.timezone}</p>
              <div className="temperature-row">
                <span className="weather-glyph" aria-hidden="true">{currentCondition[1]}</span>
                <span className="temperature">{temperature}°</span>
              </div>
              <h2 id="current-heading">{currentCondition[0]}</h2>
              <p className="feels-like">Feels like {feelsLike}°</p>
            </div>
            <div className="current-stats" aria-label="Current weather details">
              <div className="stat"><span>Rain chance</span><strong>{rainChance}</strong></div>
              <div className="stat"><span>Wind</span><strong>{Math.round(current?.wind_speed_10m ?? 0)} mph</strong></div>
              <div className="stat"><span>Humidity</span><strong>{current?.relative_humidity_2m ?? '—'}%</strong></div>
              <div className="stat"><span>Sunrise</span><strong>{formatTime(weather.daily.sunrise?.[0])}</strong></div>
            </div>
          </section>

          <section className="forecast-section" aria-labelledby="forecast-heading">
            <div className="section-heading">
              <div>
                <p className="eyebrow">The week ahead</p>
                <h2 id="forecast-heading">Seven-day forecast</h2>
              </div>
              <p className="section-aside">Highs and lows in °F</p>
            </div>
            <div className="forecast-grid">
              {days.map((date, index) => {
                const condition = weatherLabels[weather.daily.weather_code?.[index]] || ['Forecast', '•']
                return (
                  <article className={`day-card ${index === 0 ? 'is-today' : ''}`} key={date}>
                    <div className="day-card-top"><span>{formatDay(date, index)}</span><span aria-hidden="true">{condition[1]}</span></div>
                    <p className="day-condition">{condition[0]}</p>
                    <div className="day-temperatures"><strong>{Math.round(weather.daily.temperature_2m_max?.[index] ?? 0)}°</strong><span>{Math.round(weather.daily.temperature_2m_min?.[index] ?? 0)}°</span></div>
                    <div className="rain-line"><span aria-hidden="true">⌁</span> {weather.daily.precipitation_probability_max?.[index] ?? 0}% rain</div>
                  </article>
                )
              })}
            </div>
          </section>
        </>
      ) : (
        <section className="state-card">Search for a city to see its forecast.</section>
      )}

      <footer className="footer">Forecast data from Open-Meteo · No account required</footer>
    </main>
  )
}

export default App
