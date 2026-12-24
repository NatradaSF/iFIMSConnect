package sf.sfis.ifimsconnect.service;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import sf.sfis.ifimsconnect.utility.FposPermitJson;
import sf.sfis.ifimsconnect.utility.NormalizedFposPermitMapper;

@Service
@RequiredArgsConstructor
public class FidsPermitImportService {
    private final NormalizedPermitStore store;
    @Transactional
    public List<String> importPermit(FposPermitJson.Response response) {
        if(response.type()==FposPermitJson.Type.NO_DETAIL)return List.of();
        var saved=store.save(NormalizedFposPermitMapper.document(response),"FPOS","FPOS");
        store.reconcileSaved(saved,"FPOS");
        return List.of(NormalizedPermitStore.text(saved.get("id")));
    }
}
