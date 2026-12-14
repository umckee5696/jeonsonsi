// 리뷰 하나: 전문, 그 단점에 해당하는 부분(하이라이트), 별점, 작성 월 (작성자 정보는 저장하지 않음)
// 리뷰 하나가 여러 불편에 걸리면 항목마다 Quote를 따로 만들고, 형광펜 부분만 다르게 둔다
class Quote {
	private String text;
	private String highlight;
	private int star;
	private String month;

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
