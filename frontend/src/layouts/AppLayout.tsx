import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuthStore } from '../store/authStore';
import clsx from 'clsx';

const navItems = [
  { path: '/', label: 'Dashboard', exact: true },
  { path: '/logs', label: 'Logs' },
  { path: '/alerts', label: 'Alerts' },
];

export function AppLayout() {
  const navigate = useNavigate();
  const { logout, roles } = useAuthStore();

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <div className="app-shell">
      <aside className="app-shell__sidebar">
        <div className="app-shell__brand">
          <span className="app-shell__logo">CloudInfra</span>
          <span className="app-shell__subtitle">Monitor</span>
        </div>
        <nav className="app-shell__nav">
          {navItems.map((item) => (
            <NavLink
              key={item.path}
              to={item.path}
              end={item.exact}
              className={({ isActive }) =>
                clsx('app-shell__nav-link', {
                  'app-shell__nav-link--active': isActive,
                })
              }
            >
              {item.label}
            </NavLink>
          ))}
        </nav>
      </aside>
      <div className="app-shell__content">
        <header className="app-shell__header">
          <div>
            <h1 className="app-shell__title">CloudInfra Monitor</h1>
            <p className="app-shell__roles">Roles: {roles.join(', ') || 'N/A'}</p>
          </div>
          <button className="button button--ghost" onClick={handleLogout}>
            Logout
          </button>
        </header>
        <main className="app-shell__main">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
