export default function RoleBadge({ role }) {
  return <span className={`badge badge-${String(role || '').toLowerCase()}`}>{role || 'SIN ROL'}</span>;
}
