// JAXB binding derived from the supplied FILE_IN schema.
// Follows the existing filereadyout binding conventions.

package sf.sfis.ifimsconnect.esb.filereadyin;

import jakarta.xml.bind.annotation.XmlRegistry;


/**
 * This object contains factory methods for each 
 * Java content interface and Java element interface 
 * generated in the sf.sfis.ifimsconnect.esb package. 
 * <p>An ObjectFactory allows you to programatically 
 * construct new instances of the Java representation 
 * for XML content. The Java representation of XML 
 * content can consist of schema derived interfaces 
 * and classes representing the binding of schema 
 * type definitions, element declarations and model 
 * groups.  Factory methods for each of these are 
 * provided in this class.
 * 
 */
@XmlRegistry
public class ObjectFactory {


    /**
     * Create a new ObjectFactory that can be used to create new instances of schema derived classes for package: sf.sfis.ifimsconnect.esb
     * 
     */
    public ObjectFactory() {
    }

    /**
     * Create an instance of {@link sf.sfis.ifimsconnect.esb.filereadyin.MSG }
     * 
     */
    public sf.sfis.ifimsconnect.esb.filereadyin.MSG createMSG() {
        return new sf.sfis.ifimsconnect.esb.filereadyin.MSG();
    }

    /**
     * Create an instance of {@link FileTransferIN }
     * 
     */
    public FileTransferIN createFileTransferIN() {
        return new FileTransferIN();
    }

    /**
     * Create an instance of {@link FileTransferIN.MSG }
     * 
     */
    public FileTransferIN.MSG createFileTransferINMSG() {
        return new FileTransferIN.MSG();
    }

    /**
     * Create an instance of {@link FileTransferIN.MSG.BATCHFILEIN }
     * 
     */
    public FileTransferIN.MSG.BATCHFILEIN createFileTransferINMSGBATCHFILEIN() {
        return new FileTransferIN.MSG.BATCHFILEIN();
    }

    /**
     * Create an instance of {@link sf.sfis.ifimsconnect.esb.filereadyin.MSG.BATCHFILEIN }
     * 
     */
    public sf.sfis.ifimsconnect.esb.filereadyin.MSG.BATCHFILEIN createMSGBATCHFILEIN() {
        return new sf.sfis.ifimsconnect.esb.filereadyin.MSG.BATCHFILEIN();
    }

    /**
     * Create an instance of {@link FileTransferIN.MSG.BATCHFILEIN.INFOBJFILEIN }
     * 
     */
    public FileTransferIN.MSG.BATCHFILEIN.INFOBJFILEIN createFileTransferINMSGBATCHFILEININFOBJFILEIN() {
        return new FileTransferIN.MSG.BATCHFILEIN.INFOBJFILEIN();
    }

    /**
     * Create an instance of {@link sf.sfis.ifimsconnect.esb.filereadyin.MSG.BATCHFILEIN.INFOBJFILEIN }
     * 
     */
    public sf.sfis.ifimsconnect.esb.filereadyin.MSG.BATCHFILEIN.INFOBJFILEIN createMSGBATCHFILEININFOBJFILEIN() {
        return new sf.sfis.ifimsconnect.esb.filereadyin.MSG.BATCHFILEIN.INFOBJFILEIN();
    }

}
