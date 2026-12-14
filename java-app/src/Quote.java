// 화면에 보여 줄 리뷰 하나: 전문, 해당 항목의 형광펜 부분, 별점, 작성일 (작성자 정보는 저장하지 않음)
class Quote {
	private String text;
	private String highlight;
	private int star;
	private String month;    // 화면에 그대로 쓰는 날짜 글 (예: 2026.10.10 · 방문)

	Quote(String text, String highlight, int star, String month) {
		this.text = text;
		this.highlight = highlight;
		this.star = star;
		this.month = month;
	}

	String getText() { return text; }
	String getHighlight() { return highlight; }
	int getStar() { return star; }
	String getMonth() { return month; }
}
