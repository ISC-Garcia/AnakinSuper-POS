import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { User, Lock, ArrowRight, Loader2, AlertCircle } from 'lucide-react';
import { useAuthStore } from '../../store/authStore';
import styles from './Login.module.css';

const Login = () => {
    const [idEmpleado, setIdEmpleado] = useState('');
    const [contrasena, setContrasena] = useState('');
    const [loading, setLoading] = useState(false);

    const { login, error, clearError } = useAuthStore();
    const navigate = useNavigate();

    const handleIdChange = (e) => {
        setIdEmpleado(e.target.value);
        if (error) clearError();
    };

    const handlePasswordChange = (e) => {
        setContrasena(e.target.value);
        if (error) clearError();
    };

    const handleLogin = async (e) => {
        e.preventDefault();
        if (!idEmpleado.trim() || !contrasena.trim()) return;

        setLoading(true);
        const success = await login(idEmpleado.trim(), contrasena);
        setLoading(false);

        if (success) {
            navigate('/');
        }
    };

    return (
        <div className={styles.loginWrapper}>
            <div className={styles.loginCard}>
                <div className={styles.brandLogoContainer}>
                    <img src="/logo.png" alt="AnakinSuper" className={styles.brandLogoImg} />
                </div>
                <h1 className={styles.loginTitle}>Iniciar sesión</h1>

                <form className={styles.loginForm} onSubmit={handleLogin}>
                    <div className={styles.inputGroup}>
                        <label htmlFor="idEmpleado" className={styles.inputLabel}>
                            <span>Número de empleado</span>
                        </label>
                        <div className={styles.inputWrapper}>
                            <input
                                id="idEmpleado"
                                autoComplete="username"
                                type="text"
                                placeholder="Ej. 1"
                                value={idEmpleado}
                                onChange={handleIdChange}
                                disabled={loading}
                                autoFocus
                                required
                            />
                            <User size={18} className={styles.inputIcon} />
                        </div>
                    </div>

                    <div className={styles.inputGroup}>
                        <label htmlFor="contrasena" className={styles.inputLabel}>
                            <span>Contraseña</span>
                        </label>
                        <div className={styles.inputWrapper}>
                            <input
                                id="contrasena"
                                autoComplete="current-password"
                                type="password"
                                placeholder="••••••••"
                                value={contrasena}
                                onChange={handlePasswordChange}
                                disabled={loading}
                                required
                            />
                            <Lock size={18} className={styles.inputIcon} />
                        </div>
                    </div>

                    {error && (
                        <div className={styles.loginError}>
                            <AlertCircle size={18} style={{ flexShrink: 0 }} />
                            <span>{error}</span>
                        </div>
                    )}

                    <button type="submit" className={styles.btnLogin} disabled={loading || !idEmpleado.trim() || !contrasena.trim()}>
                        {loading ? (
                            <>
                                <Loader2 size={18} className="animate-spin" /> Ingresando…
                            </>
                        ) : (
                            <>
                                Entrar <ArrowRight size={18} />
                            </>
                        )}
                    </button>
                </form>
            </div>
        </div>
    );
};

export default Login;