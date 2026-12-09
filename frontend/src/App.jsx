
import { useState, useEffect } from "react";
import "./App.css";

const API = "http://localhost:8080/api/users";

function App() {
  const [username, setUsername] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [usernameStatus, setUsernameStatus] = useState("");
  const [emailStatus, setEmailStatus] = useState("");
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("");
  const [showPassword, setShowPassword] = useState(false);

  // Username availability check
  useEffect(() => {
    const value = username.trim();
    setUsernameStatus("");

    if (value.length < 3) return;

    const timer = setTimeout(async () => {
      setUsernameStatus("checking");

      try {
        const response = await fetch(
          `${API}/check-username?username=${encodeURIComponent(value)}`
        );

        if (!response.ok) throw new Error("Username check failed");

        const data = await response.json();
        setUsernameStatus(data.available ? "available" : "taken");
      } catch {
        setUsernameStatus("error");
      }
    }, 500);

    return () => clearTimeout(timer);
  }, [username]);

  // Email availability check
  useEffect(() => {
    const value = email.trim();
    setEmailStatus("");

    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value)) return;

    const timer = setTimeout(async () => {
      setEmailStatus("checking");

      try {
        const response = await fetch(
          `${API}/check-email?email=${encodeURIComponent(value)}`
        );

        if (!response.ok) throw new Error("Email check failed");

        const data = await response.json();
        setEmailStatus(data.available ? "available" : "taken");
      } catch {
        setEmailStatus("error");
      }
    }, 500);

    return () => clearTimeout(timer);
  }, [email]);

  // Registration
  const handleRegister = async (e) => {
    e.preventDefault();
    setMessage("");

    if (username.trim().length < 3) {
      setMessage("Username must contain at least 3 characters.");
      return;
    }

    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
      setMessage("Please enter a valid email address.");
      return;
    }

    if (password.length < 8) {
      setMessage("Password must contain at least 8 characters.");
      return;
    }

    setLoading(true);

    try {
      const response = await fetch(`${API}/register`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          username,
          email,
          password,
        }),
      });

      const data = await response.json();

      if (!response.ok) {
        setMessage(data.message || "Registration failed.");
        return;
      }

      setMessage("Account created successfully!");
      setUsername("");
      setEmail("");
      setPassword("");
      setUsernameStatus("");
      setEmailStatus("");
    } catch {
      setMessage("Cannot connect to server. Please try again.");
    } finally {
      setLoading(false);
    }
  };

  const renderStatus = (status) => {
    if (status === "checking") return "Checking availability...";
    if (status === "available") return "✓ Available";
    if (status === "taken") return "✕ Already taken";
    if (status === "error") return "Unable to check. Try again.";
    return "";
  };

  return (
    <div className="app">
      <div className="signup-card">

        <div className="brand-section">
          <div className="logo">10B</div>
          <span className="brand-name">TEN BILLION</span>
        </div>

        <div className="heading-section">
          <div className="eyebrow">
            <span className="live-dot"></span>
            JOIN OUR PLATFORM
          </div>

          <h1>
            Create your
            <br />
            <span>account.</span>
          </h1>

          <p className="subtitle">
            Start your journey with a fast, secure
            and reliable registration experience.
          </p>
        </div>

        <form onSubmit={handleRegister}>

          <div className="form-group">
            <label htmlFor="username">USERNAME</label>

            <div className={`input-wrapper ${usernameStatus}`}>
              <span className="input-icon">♙</span>

              <input
                id="username"
                type="text"
                placeholder="Choose a username"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                required
              />

              {usernameStatus === "checking" && (
                <span className="status-icon spinner"></span>
              )}

              {usernameStatus === "available" && (
                <span className="status-icon success-icon">✓</span>
              )}

              {usernameStatus === "taken" && (
                <span className="status-icon error-icon">✕</span>
              )}
            </div>

            <p className={`status ${usernameStatus}`}>
              {renderStatus(usernameStatus)}
            </p>
          </div>

          <div className="form-group">
            <label htmlFor="email">EMAIL ADDRESS</label>

            <div className={`input-wrapper ${emailStatus}`}>
              <span className="input-icon">✉</span>

              <input
                id="email"
                type="email"
                placeholder="Enter your email address"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                required
              />

              {emailStatus === "checking" && (
                <span className="status-icon spinner"></span>
              )}

              {emailStatus === "available" && (
                <span className="status-icon success-icon">✓</span>
              )}

              {emailStatus === "taken" && (
                <span className="status-icon error-icon">✕</span>
              )}
            </div>

            <p className={`status ${emailStatus}`}>
              {renderStatus(emailStatus)}
            </p>
          </div>

          <div className="form-group">
            <label htmlFor="password">PASSWORD</label>

            <div className="input-wrapper">
              <span className="input-icon">♢</span>

              <input
                id="password"
                type={showPassword ? "text" : "password"}
                placeholder="Create a strong password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                minLength={8}
                required
              />

              <button
                type="button"
                className="password-toggle"
                onClick={() => setShowPassword(!showPassword)}
                aria-label={showPassword ? "Hide password" : "Show password"}
              >
                {showPassword ? "Hide" : "Show"}
              </button>
            </div>
            <p className="password-hint">
              Minimum 8 characters
            </p>
          </div>

          <button
            type="submit"
            className="submit-btn"
            disabled={loading}
          >
            <span>
              {loading ? "Creating Account..." : "Create Account"}
            </span>
            <span className="arrow">→</span>
          </button>

        </form>

        {message && (
          <p className={`message ${
            message === "Account created successfully!"
              ? "success-message"
              : "error-message"
          }`}>
            {message}
          </p>
        )}

        <div className="footer">
          <div className="footer-line"></div>

          <div className="security-info">
            <span className="security-icon">◈</span>
            <span>SECURE REGISTRATION</span>
          </div>

          <p>
            Account availability powered by
            <strong> Spring Boot & Redis</strong>
          </p>
        </div>

      </div>

      <div className="bottom-note">
        © 2026 10B. All rights reserved.
      </div>
    </div>
  );
}

export default App;
