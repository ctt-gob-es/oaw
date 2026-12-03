/*******************************************************************************
* Copyright (C) 2012 INTECO, Instituto Nacional de Tecnologías de la Comunicación, 
* This program is licensed and may be used, modified and redistributed under the terms
* of the European Public License (EUPL), either version 1.2 or (at your option) any later 
* version as soon as they are approved by the European Commission.
* Unless required by applicable law or agreed to in writing, software distributed under the 
* License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF 
* ANY KIND, either express or implied. See the License for the specific language governing 
* permissions and more details.
* You should have received a copy of the EUPL1.2 license along with this program; if not, 
* you may find it at http://eur-lex.europa.eu/legal-content/EN/TXT/?uri=CELEX:32017D0863
* - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
* Modificaciones: MINHAFP (Ministerio de Hacienda y Función Pública) 
* Email: observ.accesibilidad@correo.gob.es
******************************************************************************/
package es.inteco.rastreador2.utils;

import es.inteco.common.Constants;

import javax.servlet.jsp.JspException;
import javax.servlet.jsp.JspWriter;
import javax.servlet.jsp.tagext.TagSupport;
import java.io.IOException;
import java.util.Collection;

/**
 * The Class MenuTag.
 */
public class MenuTag extends TagSupport {

    /** The Constant serialVersionUID. */
    private static final long serialVersionUID = 1L;

    /** The roles. */
    private String roles = null;
    /** The no roles. */
    private String noRoles = null;

    /**
     * Gets the roles.
     *
     * @return the roles
     */
    public String getRoles() { return roles; }

    /**
     * Sets the roles.
     *
     * @param roles the new roles
     */
    public void setRoles(String roles) { this.roles = roles; }

    /**
     * Gets the no roles.
     *
     * @return the no roles
     */
    public String getNoRoles() { return noRoles; }

    /**
     * Sets the no roles.
     *
     * @param noRoles the new no roles
     */
    public void setNoRoles(String noRoles) { this.noRoles = noRoles; }

    /**
     * Checks whether current user has at least one of the required roles.
     * Secure-by-default: if session roles are missing, returns false.
     */
    private boolean containsUserRol(String requiredRoles) {
        if (requiredRoles == null) {
            return false;
        }

        // Session may not exist in some error/redirect flows
        if (pageContext.getSession() == null) {
            return false;
        }

        final Object sessionRolesObj = pageContext.getSession().getAttribute(Constants.ROLE);
        if (sessionRolesObj == null) {
            return false;
        }

        final String[] required = requiredRoles.split(";");
        if (required.length == 0) {
            return false;
        }

        // Support the most common representations without crashing
        if (sessionRolesObj instanceof Collection) {
            Collection<Object> sessionRoles = (Collection<Object>) sessionRolesObj;
            for (String r : required) {
                if (r != null && sessionRoles.contains(r)) {
                    return true;
                }
            }
            return false;
        }

        if (sessionRolesObj instanceof String) {
            String sessionRoles = (String) sessionRolesObj;
            for (String r : required) {
                if (r != null && sessionRoles.contains(r)) { // conservative; could be improved to exact match
                    return true;
                }
            }
            return false;
        }

        // Fallback: single role object in session
        final String singleRole = String.valueOf(sessionRolesObj);
        for (String r : required) {
            if (r != null && r.equals(singleRole)) {
                return true;
            }
        }
        return false;
    }

    /**
	 * Do start tag.
	 *
	 * @return the int
	 * @throws JspException the jsp exception
	 */
    @Override
    public int doStartTag() throws JspException {
        // If roles attribute is not provided, never show
        if (this.roles == null) {
            return SKIP_BODY;
        }

        if (this.noRoles != null) {
            if (containsUserRol(this.roles) && !containsUserRol(this.noRoles)) {
                return EVAL_BODY_INCLUDE;
            }
        } else {
            if (containsUserRol(this.roles)) {
                return EVAL_BODY_INCLUDE;
            }
        }
        return SKIP_BODY;
    }

    /**
	 * Do end tag.
	 *
	 * @return the int
	 * @throws JspException the jsp exception
	 */
    @Override
    public int doEndTag() throws JspException {
        // Imprime el elemento de cierre.
        JspWriter writer = pageContext.getOut();
        try {
            writer.print("");
        } catch (IOException e) {
            throw new JspException(e);
        }
        return EVAL_PAGE;
    }
}
