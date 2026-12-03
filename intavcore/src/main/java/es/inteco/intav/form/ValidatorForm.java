package es.inteco.intav.form;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ValidatorForm {

	/** The status. */
	private Integer status;
	
	/** The url. */
	private String url;


	/** The percentage of pdf allowed in a crawling */
	private Integer pdfPercentage;
    
}
