import { useState } from "react";
import { Link } from "react-router-dom";
import { register } from "../services/AuthService";
import AuthLayout from "./AuthLayout";

const RegisterComponent = () => {
  const [form, setForm] = useState({
    username: "",
    email: "",
    password: "",
  });
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [loading, setLoading] = useState(false);

  const handleChange = (e) =>
    setForm({ ...form, [e.target.name]: e.target.value });

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError("");
    setSuccess("");
    setLoading(true);
    try {
      const response = await register(form);
      setSuccess(response.data);
      setForm({ username: "", email: "", password: "" });
    } catch (err) {
      setError(typeof err.response?.data === "string" ? err.response.data : err.response?.data?.message || "Registration failed");
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthLayout title="Register">
      {error && <div className="alert alert-danger" role="alert">{error}</div>}
      {success && <div className="alert alert-success" role="status">{success}</div>}
      <form onSubmit={handleSubmit}>
        <div className="mb-3">
          <label className="form-label" htmlFor="register-username">Username</label>
          <input
            id="register-username"
            type="text"
            name="username"
            className="form-control"
            autoComplete="username"
            value={form.username}
            onChange={handleChange}
            required
          />
        </div>
        <div className="mb-3">
          <label className="form-label" htmlFor="register-email">Email</label>
          <input
            id="register-email"
            type="email"
            name="email"
            className="form-control"
            autoComplete="email"
            value={form.email}
            onChange={handleChange}
            required
          />
        </div>
        <div className="mb-3">
          <label className="form-label" htmlFor="register-password">Password</label>
          <input
            id="register-password"
            type="password"
            name="password"
            className="form-control"
            autoComplete="new-password"
            aria-describedby="register-password-hint"
            value={form.password}
            onChange={handleChange}
            required
          />
          <div id="register-password-hint" className="form-text">At least 6 characters.</div>
        </div>
        <p className="text-muted small">An administrator approves new accounts before first login.</p>
        <button type="submit" className="btn btn-primary w-100" disabled={loading}>
          {loading ? "Creating account..." : "Register"}
        </button>
      </form>
      <p className="auth-form-link">
        Already have an account? <Link to="/login">Login</Link>
      </p>
    </AuthLayout>
  );
};

export default RegisterComponent;
