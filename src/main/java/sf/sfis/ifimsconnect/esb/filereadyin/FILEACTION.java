// JAXB binding derived from the supplied FILE_IN schema.
// Follows the existing filereadyout binding conventions.

package sf.sfis.ifimsconnect.esb.filereadyin;

import jakarta.xml.bind.annotation.XmlEnum;
import jakarta.xml.bind.annotation.XmlType;


/**
 * <p>Java class for FILEACTION.
 * 
 * <p>The following schema fragment specifies the expected content contained within this class.
 * <p>
 * <pre>
 * &lt;simpleType name="FILEACTION">
 *   &lt;restriction base="{http://www.w3.org/2001/XMLSchema}string">
 *     &lt;whiteSpace value="preserve"/>
 *     &lt;enumeration value="HANDLEXML"/>
 *     &lt;enumeration value="HANDLEFTP"/>
 *     &lt;enumeration value="FILEREQUEST"/>
 *   &lt;/restriction>
 * &lt;/simpleType>
 * </pre>
 * 
 */
@XmlType(name = "FILEACTION")
@XmlEnum
public enum FILEACTION {

    HANDLEXML,
    HANDLEFTP,
    FILEREQUEST;

    public String value() {
        return name();
    }

    public static FILEACTION fromValue(String v) {
        return valueOf(v);
    }

}
