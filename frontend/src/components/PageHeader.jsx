function PageHeader({ title, description }) {
  return (
    <div className="page-header">
      <h1>{title}</h1>
      {description && <p className="page-description">{description}</p>}
    </div>
  );
}

export default PageHeader;
