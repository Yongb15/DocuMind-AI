function Pagination({ page, totalPages, onChange }) {
  if (totalPages <= 1) {
    return null;
  }
  return (
    <nav className="pagination" aria-label="페이지 이동">
      <button type="button" className="button" disabled={page === 0} onClick={() => onChange(page - 1)}>
        이전
      </button>
      <span>
        {page + 1} / {totalPages}
      </span>
      <button
        type="button"
        className="button"
        disabled={page + 1 >= totalPages}
        onClick={() => onChange(page + 1)}
      >
        다음
      </button>
    </nav>
  );
}

export default Pagination;
