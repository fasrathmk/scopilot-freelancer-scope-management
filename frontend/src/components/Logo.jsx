import logo from '../assets/scopilot-logo.svg'

export default function Logo({ className = 'h-10 w-auto', alt = 'Scopilot' }) {
  return <img src={logo} alt={alt} className={className} />
}
