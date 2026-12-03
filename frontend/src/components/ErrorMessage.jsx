function ErrorMessage({ error }) {
  if (!error) {
    return null;
  }
  return (
    <div className="alert alert-error" role="alert">
      {error.message}
      {error.code && <span className="error-code">({error.code})</span>}
    </div>
  );
}

export default ErrorMessage;
