// JAXB binding derived from the supplied FILE_IN schema.
// Follows the existing filereadyout binding conventions.

package sf.sfis.ifimsconnect.esb.filereadyin;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlSchemaType;
import jakarta.xml.bind.annotation.XmlType;


/**
 * <p>Java class for FileTransfer_IN complex type.
 * 
 * <p>The following schema fragment specifies the expected content contained within this class.
 * 
 * <pre>
 * &lt;complexType name="FileTransfer_IN">
 *   &lt;complexContent>
 *     &lt;restriction base="{http://www.w3.org/2001/XMLSchema}anyType">
 *       &lt;sequence>
 *         &lt;element name="MSG">
 *           &lt;complexType>
 *             &lt;complexContent>
 *               &lt;restriction base="{http://www.w3.org/2001/XMLSchema}anyType">
 *                 &lt;sequence>
 *                   &lt;element name="BATCHFILE_IN" minOccurs="0">
 *                     &lt;complexType>
 *                       &lt;complexContent>
 *                         &lt;restriction base="{http://www.w3.org/2001/XMLSchema}anyType">
 *                           &lt;sequence>
 *                             &lt;element name="INFOBJ_FILE_IN">
 *                               &lt;complexType>
 *                                 &lt;complexContent>
 *                                   &lt;restriction base="{http://www.w3.org/2001/XMLSchema}anyType">
 *                                     &lt;sequence>
 *                                       &lt;element name="ORIGIN" type="{}MESSAGEORIGIN"/>
 *                                       &lt;element name="FILENAME" type="{}FILENAME"/>
 *                                       &lt;element name="FILEACTION" type="{}FILEACTION"/>
 *                                       &lt;element name="TIMESTAMP" type="{}TIMESTAMP"/>
 *                                       &lt;element name="CONTENT_IN" type="{http://www.w3.org/2001/XMLSchema}string"/>
 *                                     &lt;/sequence>
 *                                   &lt;/restriction>
 *                                 &lt;/complexContent>
 *                               &lt;/complexType>
 *                             &lt;/element>
 *                           &lt;/sequence>
 *                         &lt;/restriction>
 *                       &lt;/complexContent>
 *                     &lt;/complexType>
 *                   &lt;/element>
 *                 &lt;/sequence>
 *               &lt;/restriction>
 *             &lt;/complexContent>
 *           &lt;/complexType>
 *         &lt;/element>
 *       &lt;/sequence>
 *     &lt;/restriction>
 *   &lt;/complexContent>
 * &lt;/complexType>
 * </pre>
 * 
 * 
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "FileTransfer_IN", propOrder = {
    "msg"
})
public class FileTransferIN {

    @XmlElement(name = "MSG", required = true)
    protected FileTransferIN.MSG msg;

    /**
     * Gets the value of the msg property.
     * 
     * @return
     *     possible object is
     *     {@link FileTransferIN.MSG }
     *     
     */
    public FileTransferIN.MSG getMSG() {
        return msg;
    }

    /**
     * Sets the value of the msg property.
     * 
     * @param value
     *     allowed object is
     *     {@link FileTransferIN.MSG }
     *     
     */
    public void setMSG(FileTransferIN.MSG value) {
        this.msg = value;
    }


    /**
     * <p>Java class for anonymous complex type.
     * 
     * <p>The following schema fragment specifies the expected content contained within this class.
     * 
     * <pre>
     * &lt;complexType>
     *   &lt;complexContent>
     *     &lt;restriction base="{http://www.w3.org/2001/XMLSchema}anyType">
     *       &lt;sequence>
     *         &lt;element name="BATCHFILE_IN" minOccurs="0">
     *           &lt;complexType>
     *             &lt;complexContent>
     *               &lt;restriction base="{http://www.w3.org/2001/XMLSchema}anyType">
     *                 &lt;sequence>
     *                   &lt;element name="INFOBJ_FILE_IN">
     *                     &lt;complexType>
     *                       &lt;complexContent>
     *                         &lt;restriction base="{http://www.w3.org/2001/XMLSchema}anyType">
     *                           &lt;sequence>
     *                             &lt;element name="ORIGIN" type="{}MESSAGEORIGIN"/>
     *                             &lt;element name="FILENAME" type="{}FILENAME"/>
     *                             &lt;element name="FILEACTION" type="{}FILEACTION"/>
     *                             &lt;element name="TIMESTAMP" type="{}TIMESTAMP"/>
     *                             &lt;element name="CONTENT_IN" type="{http://www.w3.org/2001/XMLSchema}string"/>
     *                           &lt;/sequence>
     *                         &lt;/restriction>
     *                       &lt;/complexContent>
     *                     &lt;/complexType>
     *                   &lt;/element>
     *                 &lt;/sequence>
     *               &lt;/restriction>
     *             &lt;/complexContent>
     *           &lt;/complexType>
     *         &lt;/element>
     *       &lt;/sequence>
     *     &lt;/restriction>
     *   &lt;/complexContent>
     * &lt;/complexType>
     * </pre>
     * 
     * 
     */
    @XmlAccessorType(XmlAccessType.FIELD)
    @XmlType(name = "", propOrder = {
        "batchfilein"
    })
    public static class MSG {

        @XmlElement(name = "BATCHFILE_IN")
        protected FileTransferIN.MSG.BATCHFILEIN batchfilein;

        /**
         * Gets the value of the batchfilein property.
         * 
         * @return
         *     possible object is
         *     {@link FileTransferIN.MSG.BATCHFILEIN }
         *     
         */
        public FileTransferIN.MSG.BATCHFILEIN getBATCHFILEIN() {
            return batchfilein;
        }

        /**
         * Sets the value of the batchfilein property.
         * 
         * @param value
         *     allowed object is
         *     {@link FileTransferIN.MSG.BATCHFILEIN }
         *     
         */
        public void setBATCHFILEIN(FileTransferIN.MSG.BATCHFILEIN value) {
            this.batchfilein = value;
        }


        /**
         * <p>Java class for anonymous complex type.
         * 
         * <p>The following schema fragment specifies the expected content contained within this class.
         * 
         * <pre>
         * &lt;complexType>
         *   &lt;complexContent>
         *     &lt;restriction base="{http://www.w3.org/2001/XMLSchema}anyType">
         *       &lt;sequence>
         *         &lt;element name="INFOBJ_FILE_IN">
         *           &lt;complexType>
         *             &lt;complexContent>
         *               &lt;restriction base="{http://www.w3.org/2001/XMLSchema}anyType">
         *                 &lt;sequence>
         *                   &lt;element name="ORIGIN" type="{}MESSAGEORIGIN"/>
         *                   &lt;element name="FILENAME" type="{}FILENAME"/>
         *                   &lt;element name="FILEACTION" type="{}FILEACTION"/>
         *                   &lt;element name="TIMESTAMP" type="{}TIMESTAMP"/>
         *                   &lt;element name="CONTENT_IN" type="{http://www.w3.org/2001/XMLSchema}string"/>
         *                 &lt;/sequence>
         *               &lt;/restriction>
         *             &lt;/complexContent>
         *           &lt;/complexType>
         *         &lt;/element>
         *       &lt;/sequence>
         *     &lt;/restriction>
         *   &lt;/complexContent>
         * &lt;/complexType>
         * </pre>
         * 
         * 
         */
        @XmlAccessorType(XmlAccessType.FIELD)
        @XmlType(name = "", propOrder = {
            "infobjfilein"
        })
        public static class BATCHFILEIN {

            @XmlElement(name = "INFOBJ_FILE_IN", required = true)
            protected FileTransferIN.MSG.BATCHFILEIN.INFOBJFILEIN infobjfilein;

            /**
             * Gets the value of the infobjfilein property.
             * 
             * @return
             *     possible object is
             *     {@link FileTransferIN.MSG.BATCHFILEIN.INFOBJFILEIN }
             *     
             */
            public FileTransferIN.MSG.BATCHFILEIN.INFOBJFILEIN getINFOBJFILEIN() {
                return infobjfilein;
            }

            /**
             * Sets the value of the infobjfilein property.
             * 
             * @param value
             *     allowed object is
             *     {@link FileTransferIN.MSG.BATCHFILEIN.INFOBJFILEIN }
             *     
             */
            public void setINFOBJFILEIN(FileTransferIN.MSG.BATCHFILEIN.INFOBJFILEIN value) {
                this.infobjfilein = value;
            }


            /**
             * <p>Java class for anonymous complex type.
             * 
             * <p>The following schema fragment specifies the expected content contained within this class.
             * 
             * <pre>
             * &lt;complexType>
             *   &lt;complexContent>
             *     &lt;restriction base="{http://www.w3.org/2001/XMLSchema}anyType">
             *       &lt;sequence>
             *         &lt;element name="ORIGIN" type="{}MESSAGEORIGIN"/>
             *         &lt;element name="FILENAME" type="{}FILENAME"/>
             *         &lt;element name="FILEACTION" type="{}FILEACTION"/>
             *         &lt;element name="TIMESTAMP" type="{}TIMESTAMP"/>
             *         &lt;element name="CONTENT_IN" type="{http://www.w3.org/2001/XMLSchema}string"/>
             *       &lt;/sequence>
             *     &lt;/restriction>
             *   &lt;/complexContent>
             * &lt;/complexType>
             * </pre>
             * 
             * 
             */
            @XmlAccessorType(XmlAccessType.FIELD)
            @XmlType(name = "", propOrder = {
                "origin",
                "filename",
                "fileaction",
                "timestamp",
                "contentin"
            })
            public static class INFOBJFILEIN {

                @XmlElement(name = "ORIGIN", required = true)
                protected String origin;
                @XmlElement(name = "FILENAME", required = true)
                protected String filename;
                @XmlElement(name = "FILEACTION", required = true)
                @XmlSchemaType(name = "string")
                protected FILEACTION fileaction;
                @XmlElement(name = "TIMESTAMP", required = true)
                protected String timestamp;
                @XmlElement(name = "CONTENT_IN", required = true)
                protected String contentin;

                /**
                 * Gets the value of the origin property.
                 * 
                 * @return
                 *     possible object is
                 *     {@link String }
                 *     
                 */
                public String getORIGIN() {
                    return origin;
                }

                /**
                 * Sets the value of the origin property.
                 * 
                 * @param value
                 *     allowed object is
                 *     {@link String }
                 *     
                 */
                public void setORIGIN(String value) {
                    this.origin = value;
                }

                /**
                 * Gets the value of the filename property.
                 * 
                 * @return
                 *     possible object is
                 *     {@link String }
                 *     
                 */
                public String getFILENAME() {
                    return filename;
                }

                /**
                 * Sets the value of the filename property.
                 * 
                 * @param value
                 *     allowed object is
                 *     {@link String }
                 *     
                 */
                public void setFILENAME(String value) {
                    this.filename = value;
                }

                /**
                 * Gets the value of the fileaction property.
                 * 
                 * @return
                 *     possible object is
                 *     {@link FILEACTION }
                 *     
                 */
                public FILEACTION getFILEACTION() {
                    return fileaction;
                }

                /**
                 * Sets the value of the fileaction property.
                 * 
                 * @param value
                 *     allowed object is
                 *     {@link FILEACTION }
                 *     
                 */
                public void setFILEACTION(FILEACTION value) {
                    this.fileaction = value;
                }

                /**
                 * Gets the value of the timestamp property.
                 * 
                 * @return
                 *     possible object is
                 *     {@link String }
                 *     
                 */
                public String getTIMESTAMP() {
                    return timestamp;
                }

                /**
                 * Sets the value of the timestamp property.
                 * 
                 * @param value
                 *     allowed object is
                 *     {@link String }
                 *     
                 */
                public void setTIMESTAMP(String value) {
                    this.timestamp = value;
                }

                /**
                 * Gets the value of the contentin property.
                 * 
                 * @return
                 *     possible object is
                 *     {@link String }
                 *     
                 */
                public String getCONTENTIN() {
                    return contentin;
                }

                /**
                 * Sets the value of the contentin property.
                 * 
                 * @param value
                 *     allowed object is
                 *     {@link String }
                 *     
                 */
                public void setCONTENTIN(String value) {
                    this.contentin = value;
                }

            }

        }

    }

}
